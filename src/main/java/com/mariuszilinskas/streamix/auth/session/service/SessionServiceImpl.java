package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.auth.session.model.UserStatus;
import com.mariuszilinskas.streamix.auth.session.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.session.exception.SessionExpiredException;
import com.mariuszilinskas.streamix.auth.session.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.auth.session.util.SessionUtils;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.UUID;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserService userService;

    @Override
    public TokenIssueResponse issueTokens(AuthDetails authDetails) {
        log.info("Issuing tokens for User [userId: {}]", authDetails.userId());

        checkUserSuspended(authDetails.status());

        UUID tokenId = UUID.randomUUID();
        String accessToken = jwtService.generateAccessToken(authDetails);
        String refreshToken = jwtService.generateRefreshToken(tokenId, authDetails);

        refreshTokenService.createRefreshToken(tokenId, authDetails.userId());
        return new TokenIssueResponse(accessToken, refreshToken);
    }

    @Override
    public void refreshTokens(HttpServletRequest request, HttpServletResponse response) {
        log.info("Refreshing auth tokens");
        String refreshToken = jwtService.extractRefreshToken(request);

        if (refreshToken == null || refreshToken.isEmpty()) {
            log.error("Refresh token is null");
            throw new SessionExpiredException();
        }

        jwtService.validateRefreshToken(refreshToken);
        UUID userId = jwtService.extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME);

        AuthDetails authDetails = fetchAuthDetails(() -> userService.getUserAuthDetailsWithId(userId));
        checkUserSuspended(authDetails.status());

        UUID oldTokenId = jwtService.extractRefreshTokenId(refreshToken);
        UUID newTokenId = UUID.randomUUID();
        refreshTokenService.rotateRefreshToken(oldTokenId, newTokenId, authDetails.userId());
        jwtService.setAuthCookies(response, authDetails, newTokenId);
    }

    private AuthDetails fetchAuthDetails(Supplier<AuthDetails> supplier) {
        try {
            return supplier.get();
        } catch (ResourceNotFoundException ex) {
            throw new CredentialsValidationException();
        }
    }

    @Override
    public void logoutUser(HttpServletRequest request, HttpServletResponse response, UUID userId) {
        log.info("Logging out User [userId: {}]", userId);
        try {
            String refreshToken = jwtService.extractRefreshToken(request);
            if (refreshToken != null && !refreshToken.isEmpty()) {
                UUID tokenId = jwtService.extractRefreshTokenId(refreshToken);
                refreshTokenService.deleteRefreshToken(tokenId, userId);
            }
        } finally {
            jwtService.clearAuthCookies(response);
        }
    }

    // Denies access when the user's account is suspended, locked, or inactive.
    private static void checkUserSuspended(UserStatus status) {
        if (EnumSet.of(UserStatus.SUSPENDED, UserStatus.LOCKED, UserStatus.INACTIVE).contains(status)) {
            throw new UserStatusAccessException(status.toString());
        }
    }

}
