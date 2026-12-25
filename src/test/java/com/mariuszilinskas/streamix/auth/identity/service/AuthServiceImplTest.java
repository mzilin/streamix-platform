package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.TokenGrpcClient;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
    private TokenGrpcClient tokenGrpcClient;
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

    @ParameterizedTest
    @EnumSource(names = {"PENDING", "ACTIVE"})
    void authenticatesAndSetsCookiesAfterPasswordVerification(UserStatus status) {
        // Arrange
        var tokens = new TokenIssueResponse("access-token", "refresh-token");
        var user = new AuthDetails(
                authDetails.userId(),
                authDetails.roles(),
                authDetails.authorities(),
                status
        );
        when(userService.getUserAuthDetailsWithEmail(loginRequest.email())).thenReturn(user);
        when(tokenGrpcClient.issueTokens(user)).thenReturn(tokens);

        // Act
        authService.authenticateUser(loginRequest, response);

        // Assert
        var order = inOrder(passwordService, tokenGrpcClient, jwtService);
        order.verify(passwordService).verifyPassword(passwordRequest);
        order.verify(tokenGrpcClient).issueTokens(user);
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
        verifyNoInteractions(tokenGrpcClient, jwtService);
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
        verifyNoInteractions(passwordService, tokenGrpcClient, jwtService);
    }

    @ParameterizedTest
    @EnumSource(names = {"INACTIVE", "LOCKED", "SUSPENDED"})
    void rejectsBlockedUserBeforeVerifyingPassword(UserStatus status) {
        // Arrange
        var user = new AuthDetails(
                authDetails.userId(),
                authDetails.roles(),
                authDetails.authorities(),
                status
        );
        when(userService.getUserAuthDetailsWithEmail(loginRequest.email())).thenReturn(user);

        // Act & Assert
        assertThrows(
                UserStatusAccessException.class,
                () -> authService.authenticateUser(loginRequest, response)
        );

        // Assert
        verifyNoInteractions(passwordService, tokenGrpcClient, jwtService);
    }
}
