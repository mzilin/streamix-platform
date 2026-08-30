package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.dto.*;
import com.mariuszilinskas.streamix.auth.session.util.SessionUtils;
import com.mariuszilinskas.streamix.auth.session.enums.UserRole;
import com.mariuszilinskas.streamix.auth.session.enums.UserStatus;
import com.mariuszilinskas.streamix.auth.session.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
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

        doNothing().when(refreshTokenService).createNewRefreshToken(any(UUID.class), eq(userId));
        when(jwtService.generateAccessToken(authDetails)).thenReturn(accessToken);
        when(jwtService.generateRefreshToken(any(UUID.class), eq(authDetails))).thenReturn(refreshTokenStr);

        // Act
        TokenIssueResponse response = sessionService.issueTokens(authDetails);

        // Assert
        assertNotNull(response);
        assertEquals(accessToken, response.accessToken());
        assertEquals(refreshTokenStr, response.refreshToken());

        verify(refreshTokenService, times(1)).createNewRefreshToken(any(UUID.class), eq(userId));
        verify(jwtService, times(1)).generateAccessToken(authDetails);
        verify(jwtService, times(1)).generateRefreshToken(any(UUID.class), eq(authDetails));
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
        doNothing().when(refreshTokenService).createNewRefreshToken(any(UUID.class), eq(userId));
        doNothing().when(jwtService).setAuthCookies(eq(mockResponse), eq(authDetails), any(UUID.class));
        doNothing().when(refreshTokenService).deleteRefreshToken(tokenId);

        // Act
        sessionService.refreshTokens(mockRequest, mockResponse);

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);
        verify(jwtService, times(1)).validateRefreshToken(refreshToken);
        verify(jwtService, times(1)).extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME);
        verify(userService, times(1)).getUserAuthDetailsWithId(userId);
        verify(jwtService, times(1)).extractRefreshTokenId(refreshToken);
        verify(refreshTokenService, times(1)).createNewRefreshToken(any(UUID.class), eq(userId));
        verify(jwtService, times(1)).setAuthCookies(eq(mockResponse), eq(authDetails), any(UUID.class));
        verify(refreshTokenService, times(1)).deleteRefreshToken(tokenId);
    }

    @Test
    void testRefreshAuthTokens_RefreshTokenIsNull() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(null);

        // Act & Assert
        assertThrows(SessionExpiredException.class, () -> sessionService.refreshTokens(mockRequest, mockResponse));

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);

        verify(jwtService, never()).validateRefreshToken(anyString());
        verify(jwtService, never()).extractUserIdFromToken(anyString(), anyString());
        verify(userService, never()).getUserAuthDetailsWithId(any(UUID.class));
        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).createNewRefreshToken(any(UUID.class), any(UUID.class));
        verify(jwtService, never()).setAuthCookies(any(HttpServletResponse.class), any(AuthDetails.class), any(UUID.class));
        verify(refreshTokenService, never()).deleteRefreshToken(any(UUID.class));
    }

    @Test
    void testRefreshAuthTokens_RefreshTokenNotFound() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        doThrow(new JwtTokenValidationException()).when(jwtService).validateRefreshToken(refreshToken);

        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> sessionService.refreshTokens(mockRequest, mockResponse));

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);
        verify(jwtService, times(1)).validateRefreshToken(refreshToken);

        verify(jwtService, never()).extractUserIdFromToken(anyString(), anyString());
        verify(userService, never()).getUserAuthDetailsWithId(any(UUID.class));
        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).createNewRefreshToken(any(UUID.class), any(UUID.class));
        verify(jwtService, never()).setAuthCookies(any(HttpServletResponse.class), any(AuthDetails.class), any(UUID.class));
        verify(refreshTokenService, never()).deleteRefreshToken(any(UUID.class));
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

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);
        verify(jwtService, times(1)).validateRefreshToken(refreshToken);
        verify(jwtService, times(1)).extractUserIdFromToken(refreshToken, SessionUtils.REFRESH_TOKEN_NAME);
        verify(userService, times(1)).getUserAuthDetailsWithId(userId);

        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).createNewRefreshToken(any(UUID.class), any(UUID.class));
        verify(jwtService, never()).setAuthCookies(any(HttpServletResponse.class), any(AuthDetails.class), any(UUID.class));
        verify(refreshTokenService, never()).deleteRefreshToken(any(UUID.class));
    }

    // ------------------------------------

    @Test
    void testLogoutUser_Success() {
        // Arrange
        UUID tokenId = UUID.randomUUID();

        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        when(jwtService.extractRefreshTokenId(refreshToken)).thenReturn(tokenId);
        doNothing().when(refreshTokenService).deleteRefreshToken(tokenId);

        // Act
        sessionService.logoutUser(mockRequest, mockResponse, userId);

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);
        verify(jwtService, times(1)).extractRefreshTokenId(refreshToken);
        verify(refreshTokenService, times(1)).deleteRefreshToken(tokenId);
        verify(jwtService, times(1)).clearAuthCookies(mockResponse);
    }

    @Test
    void testLogoutUser_RefreshTokenIsNull() {
        // Arrange
        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(null);

        // Act
        sessionService.logoutUser(mockRequest, mockResponse, userId);

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);
        verify(jwtService, never()).extractRefreshTokenId(anyString());
        verify(refreshTokenService, never()).deleteRefreshToken(any(UUID.class));
        verify(jwtService, times(1)).clearAuthCookies(mockResponse);
    }

    @Test
    void testLogoutUser_RefreshTokenNotFound() {
        // Arrange
        UUID nonExistingId = UUID.randomUUID();

        when(jwtService.extractRefreshToken(mockRequest)).thenReturn(refreshToken);
        when(jwtService.extractRefreshTokenId(refreshToken)).thenReturn(nonExistingId);
        doThrow(new DataIntegrityViolationException("Error deleting refresh token")).when(refreshTokenService).deleteRefreshToken(nonExistingId);

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class, () -> sessionService.logoutUser(mockRequest, mockResponse, userId));

        // Assert
        verify(jwtService, times(1)).extractRefreshToken(mockRequest);
        verify(jwtService, times(1)).extractRefreshTokenId(anyString());
        verify(refreshTokenService, times(1)).deleteRefreshToken(any(UUID.class));
        verify(jwtService, times(1)).clearAuthCookies(mockResponse);
    }

}
