package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.client.TokenGrpcClient;
import com.mariuszilinskas.streamix.accounts.user.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.LoginRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.model.UserAuthority;
import com.mariuszilinskas.streamix.accounts.user.model.UserRole;
import com.mariuszilinskas.streamix.accounts.user.model.UserStatus;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
import com.mariuszilinskas.streamix.web.exception.DownstreamServiceException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String EMAIL = "user@example.com";
    private static final String PASSWORD = "Password1!";

    @Mock
    private PasswordService passwordService;
    @Mock
    private TokenGrpcClient tokenGrpcClient;
    @Mock
    private MaskingService maskingService;
    @Mock
    private UserService userService;

    private UUID userId;
    private LoginRequest request;
    private PasswordVerificationRequest verificationRequest;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        request = new LoginRequest(" USER@EXAMPLE.COM ", PASSWORD);
        verificationRequest = new PasswordVerificationRequest(userId, PASSWORD);
        response = new MockHttpServletResponse();
    }

    @ParameterizedTest
    @CsvSource({"PENDING, dev, Lax, false", "ACTIVE, prod, None, true"})
    void issuesCookiesAfterLocalVerification(UserStatus status, String environment, String sameSite, boolean secure) {
        // Arrange
        AuthServiceImpl authService = authService(environment);
        AuthDetailsResponse authDetails = authDetails(status);
        when(userService.getUserAuthDetailsByEmail(EMAIL)).thenReturn(authDetails);
        when(tokenGrpcClient.issueTokens(authDetails)).thenReturn(
                new TokenIssueResponse("access-token", "refresh-token"));

        // Act
        authService.authenticateUser(request, response);

        // Assert
        var order = inOrder(userService, passwordService, tokenGrpcClient);
        order.verify(userService).getUserAuthDetailsByEmail(EMAIL);
        order.verify(passwordService).verifyPassword(verificationRequest);
        order.verify(tokenGrpcClient).issueTokens(authDetails);
        var cookies = List.copyOf(response.getHeaders(HttpHeaders.SET_COOKIE));
        assertEquals(2, cookies.size());
        assertCookie(cookies.getFirst(), "vsp_access=access-token;", 900, sameSite, secure);
        assertCookie(cookies.getLast(), "vsp_refresh=refresh-token;", 604800, sameSite, secure);
    }

    @Test
    void rejectsUnknownEmailWithTheGenericCredentialsError() {
        // Arrange
        when(userService.getUserAuthDetailsByEmail(EMAIL)).thenThrow(
                new ResourceNotFoundException(User.class, "email", EMAIL));

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> authService("dev").authenticateUser(request, response));
        verifyNoInteractions(passwordService, tokenGrpcClient);
        assertTrue(response.getHeaders(HttpHeaders.SET_COOKIE).isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"INACTIVE", "LOCKED", "SUSPENDED"})
    void rejectsBlockedUsersBeforeCheckingTheirPassword(UserStatus status) {
        // Arrange
        when(userService.getUserAuthDetailsByEmail(EMAIL)).thenReturn(authDetails(status));

        // Act & Assert
        assertThrows(UserStatusAccessException.class, () -> authService("dev").authenticateUser(request, response));
        verifyNoInteractions(passwordService, tokenGrpcClient);
        assertTrue(response.getHeaders(HttpHeaders.SET_COOKIE).isEmpty());
    }

    @Test
    void rejectsInvalidPasswordsWithoutCallingSession() {
        // Arrange
        when(userService.getUserAuthDetailsByEmail(EMAIL)).thenReturn(authDetails(UserStatus.ACTIVE));
        doThrow(new CredentialsValidationException()).when(passwordService).verifyPassword(verificationRequest);

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> authService("dev").authenticateUser(request, response));
        verifyNoInteractions(tokenGrpcClient);
        assertTrue(response.getHeaders(HttpHeaders.SET_COOKIE).isEmpty());
    }

    @Test
    void leavesCookiesUnsetWhenSessionFails() {
        // Arrange
        AuthDetailsResponse authDetails = authDetails(UserStatus.ACTIVE);
        when(userService.getUserAuthDetailsByEmail(EMAIL)).thenReturn(authDetails);
        when(tokenGrpcClient.issueTokens(authDetails)).thenThrow(
                new DownstreamServiceException("accounts-session", Status.UNAVAILABLE.asRuntimeException()));

        // Act & Assert
        assertThrows(DownstreamServiceException.class, () -> authService("dev").authenticateUser(request, response));
        assertTrue(response.getHeaders(HttpHeaders.SET_COOKIE).isEmpty());
    }

    private AuthServiceImpl authService(String environment) {
        return new AuthServiceImpl(
            new JwtServiceImpl(environment),
            passwordService,
            tokenGrpcClient,
            maskingService,
            userService);
    }

    private AuthDetailsResponse authDetails(UserStatus status) {
        return new AuthDetailsResponse(userId, Set.of(UserRole.USER), Set.of(UserAuthority.MANAGE_SETTINGS), status);
    }

    private void assertCookie(String header, String nameAndValue, int maxAge, String sameSite, boolean secure) {
        assertTrue(header.startsWith(nameAndValue));
        assertTrue(header.contains("; Path=/"));
        assertTrue(header.contains("; Max-Age=" + maxAge));
        assertTrue(header.contains("; HttpOnly"));
        assertTrue(header.contains("; SameSite=" + sameSite));
        assertEquals(secure, header.contains("; Secure"));
    }

}
