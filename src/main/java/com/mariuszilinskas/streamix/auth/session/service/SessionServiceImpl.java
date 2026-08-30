package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.auth.session.enums.UserStatus;
import com.mariuszilinskas.streamix.auth.session.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.session.exception.ResourceNotFoundException;
import com.mariuszilinskas.streamix.auth.session.exception.SessionExpiredException;
import com.mariuszilinskas.streamix.auth.session.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.auth.session.util.SessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Service implementation for managing User authentication sessions.
 *
 * @author Marius Zilinskas
 */
@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

    private static final Logger logger = LoggerFactory.getLogger(SessionServiceImpl.class);
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserService userService;

    @Override
    @Transactional
    public TokenIssueResponse issueTokens(AuthDetails authDetails) {
        logger.info("Issuing tokens for User [userId: {}]", authDetails.userId());
        UUID tokenId = UUID.randomUUID();
        refreshTokenService.createNewRefreshToken(tokenId, authDetails.userId());
        String accessToken = jwtService.generateAccessToken(authDetails);
        String refreshToken = jwtService.generateRefreshToken(tokenId, authDetails);
        return new TokenIssueResponse(accessToken, refreshToken);
    }

    @Override
    @Transactional
    public void refreshTokens(HttpServletRequest request, HttpServletResponse response) {
        logger.info("Refreshing auth tokens");
        String refreshToken = jwtService.extractRefreshToken(request);

        if (refreshToken == null || refreshToken.isEmpty()) {
            logger.error("Refresh token is null");
            throw new SessionExpiredException();
        }

        jwtService.validateRefreshToken(refreshToken);
        UUID userId = jwtService.extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME);

        AuthDetails authDetails = fetchAuthDetails(() -> userService.getUserAuthDetailsWithId(userId));
        checkUserSuspended(authDetails.status());

        UUID tokenId = jwtService.extractRefreshTokenId(refreshToken);
        generateAndSetAuthTokens(response, authDetails);

        refreshTokenService.deleteRefreshToken(tokenId);
    }

    private AuthDetails fetchAuthDetails(Supplier<AuthDetails> supplier) {
        try {
            return supplier.get();
        } catch (ResourceNotFoundException ex) {
            throw new CredentialsValidationException();
        }
    }

    private void generateAndSetAuthTokens(HttpServletResponse response, AuthDetails authDetails) {
        UUID tokenId = UUID.randomUUID();
        refreshTokenService.createNewRefreshToken(tokenId, authDetails.userId());
        jwtService.setAuthCookies(response, authDetails, tokenId);
    }

    @Override
    public void logoutUser(HttpServletRequest request, HttpServletResponse response, UUID userId) {
        logger.info("Logging out User [userId: {}]", userId);
        try {
            String refreshToken = jwtService.extractRefreshToken(request);
            if (refreshToken != null && !refreshToken.isEmpty()) {
                UUID tokenId = jwtService.extractRefreshTokenId(refreshToken);
                refreshTokenService.deleteRefreshToken(tokenId);
            }
        } finally {
            jwtService.clearAuthCookies(response);
        }
    }

    private static void checkUserSuspended(UserStatus status) {
        if (EnumSet.of(UserStatus.SUSPENDED, UserStatus.LOCKED, UserStatus.INACTIVE).contains(status)) {
            throw new UserStatusAccessException(status.toString());
        }
    }

}
