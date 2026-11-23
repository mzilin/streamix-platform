package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.SessionFeignClient;
import com.mariuszilinskas.streamix.auth.identity.dto.*;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final JwtService jwtService;
    private final PasswordService passwordService;
    private final SessionFeignClient sessionFeignClient;
    private final UserService userService;
    private final OutboundApiKeyService outboundApiKeyService;

    @Override
    @Transactional
    public void authenticateUser(LoginRequest request, HttpServletResponse response) {
        logger.info("Authenticating user [email: {}]", request.email());

        AuthDetails authDetails = fetchAuthDetails(request.email());
        IdentityUtils.checkUserSuspended(authDetails.status());

        var passwordVerificationRequest = new PasswordVerificationRequest(
                authDetails.userId(), request.password()
        );
        passwordService.verifyPassword(passwordVerificationRequest);

        TokenIssueResponse tokens = sessionFeignClient.issueTokens(
                outboundApiKeyService.getApiKey("auth-session"), authDetails
        );
        jwtService.setAuthCookies(response, tokens.accessToken(), tokens.refreshToken());
    }

    private AuthDetails fetchAuthDetails(String email) {
        try {
            return userService.getUserAuthDetailsWithEmail(email);
        } catch (ResourceNotFoundException ex) {
            throw new CredentialsValidationException();
        }
    }

}
