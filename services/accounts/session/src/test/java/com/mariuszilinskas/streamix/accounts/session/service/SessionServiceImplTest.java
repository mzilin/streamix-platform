package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.dto.*;
import com.mariuszilinskas.streamix.accounts.session.exception.*;
import com.mariuszilinskas.streamix.accounts.session.model.UserRole;
import com.mariuszilinskas.streamix.accounts.session.model.UserStatus;
import com.mariuszilinskas.streamix.accounts.session.util.SessionUtils;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SessionServiceImplTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private UserService userService;

    @Mock
    private HttpServletRequest mockRequest;

    @Mock
    private HttpServletResponse mockResponse;

    @InjectMocks
    private SessionServiceImpl sessionService;

    private final UUID userId = UUID.randomUUID();
    private final UUID tokenId = UUID.randomUUID();
    private final String refreshToken = "test_refresh_token";
    private AuthDetails authDetails;

    @BeforeEach
    void setUp() {
        mockRequest = new MockHttpServletRequest();
        mockResponse = new MockHttpServletResponse();
        authDetails = new AuthDetails(userId, List.of(UserRole.USER), List.of(), UserStatus.ACTIVE);
    }

    // ------------------------------------

    @Test
    void testIssueTokens_Success() {
        // Arrange
        String accessToken = "access_token";
        String refreshTokenStr = "refresh_token";

        doNothing().when(refreshTokenService).createRefreshToken(any(UUID.class), eq(userId));
        when(jwtService.generateAccessToken(authDetails)).thenReturn(accessToken);
        when(jwtService.generateRefreshToken(any(UUID.class), eq(authDetails))).thenReturn(refreshTokenStr);

        // Act
        TokenIssueResponse response = sessionService.issueTokens(authDetails);

        // Assert
        assertNotNull(response);
        assertEquals(accessToken, response.accessToken());
        assertEquals(refreshTokenStr, response.refreshToken());

        verify(refreshTokenService).createRefreshToken(any(UUID.class), eq(userId));
        verify(jwtService).generateAccessToken(authDetails);
        verify(jwtService).generateRefreshToken(any(UUID.class), eq(authDetails));
    }

    // ------------------------------------

    @Test
    void testRefreshAuthTokens_Success() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        doNothing().when(jwtService).validateRefreshToken(refreshToken);
        when(jwtService.extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME)).thenReturn(userId);
        when(userService.getUserAuthDetailsWithId(userId)).thenReturn(authDetails);
        when(jwtService.extractRefreshTokenId(refreshToken)).thenReturn(tokenId);
        doNothing().when(refreshTokenService).rotateRefreshToken(eq(tokenId), any(UUID.class), eq(userId));
        doNothing().when(jwtService).setAuthCookies(eq(mockResponse), eq(authDetails), any(UUID.class));

        // Act
        sessionService.refreshTokens(mockRequest, mockResponse);

        // Assert
        verify(jwtService).extractRefreshToken(mockRequest);
        verify(jwtService).validateRefreshToken(refreshToken);
        verify(jwtService).extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME);
        verify(userService).getUserAuthDetailsWithId(userId);
        verify(jwtService).extractRefreshTokenId(refreshToken);
        verify(refreshTokenService).rotateRefreshToken(eq(tokenId), any(UUID.class), eq(userId));
        verify(jwtService).setAuthCookies(eq(mockResponse), eq(authDetails), any(UUID.class));
    }

    @Test
    void testRefreshAuthTokens_RefreshTokenIsNull() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(null);

        // Act & Assert
        assertThrows(SessionExpiredException.class, () -> sessionService.refreshTokens(mockRequest, mockResponse));

        verify(jwtService).extractRefreshToken(mockRequest);

        verify(jwtService, never()).validateRefreshToken(anyString());
        verify(jwtService, never()).extractUserIdFromToken(anyString(), anyString());
        verify(userService, never()).getUserAuthDetailsWithId(any(UUID.class));
        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).rotateRefreshToken(any(), any(), any());
        verify(jwtService, never()).setAuthCookies(any(), any(), any());
    }

    @Test
    void testRefreshAuthTokens_RefreshTokenNotFound() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        doThrow(new JwtTokenValidationException()).when(jwtService).validateRefreshToken(refreshToken);

        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> sessionService.refreshTokens(mockRequest, mockResponse));

        verify(jwtService).extractRefreshToken(mockRequest);
        verify(jwtService).validateRefreshToken(refreshToken);

        verify(jwtService, never()).extractUserIdFromToken(anyString(), anyString());
        verify(userService, never()).getUserAuthDetailsWithId(any(UUID.class));
        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).rotateRefreshToken(any(), any(), any());
        verify(jwtService, never()).setAuthCookies(any(), any(), any());
    }

    @Test
    void testRefreshAuthTokens_UserSuspended() {
        // Arrange
        authDetails = new AuthDetails(userId, List.of(UserRole.USER), List.of(), UserStatus.SUSPENDED);

        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        doNothing().when(jwtService).validateRefreshToken(refreshToken);
        when(jwtService.extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME)).thenReturn(userId);
        when(userService.getUserAuthDetailsWithId(userId)).thenReturn(authDetails);

        // Act & Assert
        assertThrows(UserStatusAccessException.class, () -> sessionService.refreshTokens(mockRequest, mockResponse));

        verify(jwtService).extractRefreshToken(mockRequest);
        verify(jwtService).validateRefreshToken(refreshToken);
        verify(jwtService).extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME);
        verify(userService).getUserAuthDetailsWithId(userId);

        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).rotateRefreshToken(any(), any(), any());
        verify(jwtService, never()).setAuthCookies(any(), any(), any());
    }

    @Test
    void refusesToRefreshTokensForADeletedUser() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        when(jwtService.extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME)).thenReturn(userId);
        when(userService.getUserAuthDetailsWithId(userId)).thenThrow(
                new ResourceNotFoundException(AuthDetails.class, "userId", userId));

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> sessionService.refreshTokens(mockRequest, mockResponse));
        verifyNoInteractions(refreshTokenService);
        verify(jwtService, never()).setAuthCookies(any(), any(), any());
    }

    // ------------------------------------

    @Test
    void testLogoutUser_Success() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        when(jwtService.extractRefreshTokenId(refreshToken)).thenReturn(tokenId);
        doNothing().when(refreshTokenService).deleteRefreshToken(tokenId, userId);

        // Act
        sessionService.logoutUser(mockRequest, mockResponse, userId);

        // Assert
        verify(jwtService).extractRefreshToken(mockRequest);
        verify(jwtService).extractRefreshTokenId(refreshToken);
        verify(refreshTokenService).deleteRefreshToken(tokenId, userId);
        verify(jwtService).clearAuthCookies(mockResponse);
    }

    @Test
    void testLogoutUser_RefreshTokenIsNull() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(null);

        // Act
        sessionService.logoutUser(mockRequest, mockResponse, userId);

        // Assert
        verify(jwtService).extractRefreshToken(mockRequest);
        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).deleteRefreshToken(any(), any());
        verify(jwtService).clearAuthCookies(mockResponse);
    }

}
