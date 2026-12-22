package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.TokenServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.dto.LoginRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.identity.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.auth.identity.model.UserRole;
import com.mariuszilinskas.streamix.auth.identity.model.UserStatus;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private JwtService jwtService;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TokenServiceGrpcClient tokenServiceGrpcClient;
    @Mock
    private MaskingService maskingService;
    @Mock
    private UserService userService;

    @InjectMocks
    private AuthServiceImpl authService;

    private LoginRequest loginRequest;
    private PasswordVerificationRequest passwordRequest;
    private MockHttpServletResponse response;
    private AuthDetails authDetails;

    @BeforeEach
    void setUp() {
        UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        loginRequest = new LoginRequest("user@example.com", "Password1!");
        passwordRequest = new PasswordVerificationRequest(userId, loginRequest.password());
        response = new MockHttpServletResponse();
        authDetails = new AuthDetails(userId, List.of(UserRole.USER), List.of(), UserStatus.ACTIVE);
    }

    @Test
    void authenticatesAndSetsCookiesAfterPasswordVerification() {
        // Arrange
        var tokens = new TokenIssueResponse("access-token", "refresh-token");
        when(userService.getUserAuthDetailsWithEmail(loginRequest.email())).thenReturn(authDetails);
        when(tokenServiceGrpcClient.issueTokens(authDetails)).thenReturn(tokens);

        // Act
        authService.authenticateUser(loginRequest, response);

        // Assert
        var order = inOrder(passwordService, tokenServiceGrpcClient, jwtService);
        order.verify(passwordService).verifyPassword(passwordRequest);
        order.verify(tokenServiceGrpcClient).issueTokens(authDetails);
        order.verify(jwtService).setAuthCookies(
                response,
                tokens.accessToken(),
                tokens.refreshToken()
        );
    }

    @Test
    void rejectsInvalidCredentialsBeforeIssuingTokens() {
        // Arrange
        when(userService.getUserAuthDetailsWithEmail(loginRequest.email())).thenReturn(authDetails);
        doThrow(CredentialsValidationException.class)
                .when(passwordService).verifyPassword(passwordRequest);

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> authService.authenticateUser(loginRequest, response)
        );

        // Assert
        verifyNoInteractions(tokenServiceGrpcClient, jwtService);
    }

    @Test
    void rejectsMissingUserAsInvalidCredentials() {
        // Arrange
        when(userService.getUserAuthDetailsWithEmail(loginRequest.email()))
                .thenThrow(ResourceNotFoundException.class);

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> authService.authenticateUser(loginRequest, response)
        );

        // Assert
        verifyNoInteractions(passwordService, tokenServiceGrpcClient, jwtService);
    }

    @Test
    void rejectsSuspendedUserBeforeVerifyingPassword() {
        // Arrange
        var suspendedUser = new AuthDetails(
                authDetails.userId(),
                authDetails.roles(),
                authDetails.authorities(),
                UserStatus.SUSPENDED
        );
        when(userService.getUserAuthDetailsWithEmail(loginRequest.email()))
                .thenReturn(suspendedUser);

        // Act & Assert
        assertThrows(
                UserStatusAccessException.class,
                () -> authService.authenticateUser(loginRequest, response)
        );

        // Assert
        verifyNoInteractions(passwordService, tokenServiceGrpcClient, jwtService);
    }
}
