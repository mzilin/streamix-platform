package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.TokenGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.*;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.identity.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.auth.identity.model.UserStatus;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final PasswordService passwordService;
    private final TokenGrpcClient tokenGrpcClient;
    private final MaskingService maskingService;
    private final UserService userService;

    @Override
    public void authenticateUser(LoginRequest request, HttpServletResponse response) {
        log.info("Authenticating user [email: {}]", maskingService.maskEmail(request.email()));

        AuthDetails authDetails = fetchAuthDetails(request.email());
        UserStatus status = authDetails.status();
        if (UserStatus.blocksCredentialAccess(status)) {
            throw new UserStatusAccessException(status.name());
        }

        var passwordVerificationRequest = new PasswordVerificationRequest(
                authDetails.userId(), request.password()
        );
        passwordService.verifyPassword(passwordVerificationRequest);

        TokenIssueResponse tokens = tokenGrpcClient.issueTokens(authDetails);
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
