package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.client.TokenGrpcClient;
import com.mariuszilinskas.streamix.accounts.user.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.LoginRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.accounts.user.model.UserStatus;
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

        AuthDetailsResponse authDetails = fetchAuthDetails(request.email());
        UserStatus status = authDetails.status();
        if (UserStatus.blocksCredentialAccess(status)) {
            throw new UserStatusAccessException(status.name());
        }

        var passwordVerificationRequest = new PasswordVerificationRequest(authDetails.userId(), request.password());
        passwordService.verifyPassword(passwordVerificationRequest);

        TokenIssueResponse tokens = tokenGrpcClient.issueTokens(authDetails);
        jwtService.setAuthCookies(response, tokens.accessToken(), tokens.refreshToken());
    }

    private AuthDetailsResponse fetchAuthDetails(String email) {
        try {
            return userService.getUserAuthDetailsByEmail(email);
        } catch (ResourceNotFoundException ex) {
            throw new CredentialsValidationException();
        }
    }

}
