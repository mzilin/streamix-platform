package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.config.JwtProperties;
import com.mariuszilinskas.streamix.accounts.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.accounts.session.exception.JwtTokenValidationException;
import com.mariuszilinskas.streamix.accounts.session.model.UserRole;
import com.mariuszilinskas.streamix.accounts.session.model.UserStatus;
import com.mariuszilinskas.streamix.accounts.session.util.SessionUtils;
import com.mariuszilinskas.streamix.accounts.session.util.TestUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class JwtServiceImplTest {

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private HttpServletRequest mockRequest;

    @Mock
    private HttpServletResponse mockResponse;

    private JwtServiceImpl jwtService;

    private static final String secretKey = TestUtils.secretKey;
    private static final UUID userId = TestUtils.userId;
    private static final UUID tokenId = TestUtils.tokenId;
    private static final String validAccessToken = TestUtils.validAccessToken;
    private static final String validRefreshToken = TestUtils.validRefreshToken;
    private static final String expiredAccessToken = TestUtils.expiredAccessToken;
    private static final String expiredRefreshToken = TestUtils.expiredRefreshToken;
    private static final String invalidToken = TestUtils.invalidToken;

    private AuthDetails authDetails;

    // ------------------------------------

    @BeforeEach
    void setup() {
        jwtService = new JwtServiceImpl(
                new JwtProperties(secretKey, secretKey, SessionUtils.PRODUCTION_ENV),
                refreshTokenService);

        authDetails = new AuthDetails(userId, List.of(UserRole.USER), List.of(), UserStatus.ACTIVE);

        mockRequest = mock(HttpServletRequest.class);
        mockResponse = new MockHttpServletResponse();
    }

    // ------------------------------------

    @Test
    void testGenerateAccessToken() {
        // Act
        String token = jwtService.generateAccessToken(authDetails);

        // Assert
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    // ------------------------------------

    @Test
    void testGenerateRefreshToken() {
        // Act
        String token = jwtService.generateRefreshToken(UUID.randomUUID(), authDetails);

        // Assert
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    // ------------------------------------

    @Test
    void testSetAuthCookies() {
        // Act
        jwtService.setAuthCookies(mockResponse, authDetails, tokenId);

        // Retrieve all cookies set on the response
        Collection<String> setCookieHeaders = ((MockHttpServletResponse) mockResponse).getHeaders("Set-Cookie");
        boolean accessTokenFound = false, refreshTokenFound = false;

        // Assert
        for (String header : setCookieHeaders) {
            if (header.contains(SessionUtils.ACCESS_TOKEN_NAME)) {
                accessTokenFound = true;
                assertTrue(header.contains("HttpOnly"));
                assertTrue(header.contains("Path=/"));
                assertTrue(header.contains("Secure"));
                assertTrue(header.contains("SameSite=None"));
            }
            if (header.contains(SessionUtils.REFRESH_TOKEN_NAME)) {
                refreshTokenFound = true;
                assertTrue(header.contains("HttpOnly"));
                assertTrue(header.contains("Path=/"));
                assertTrue(header.contains("Secure"));
                assertTrue(header.contains("SameSite=None"));
            }
        }

        assertTrue(accessTokenFound);
        assertTrue(refreshTokenFound);
    }

    // ------------------------------------

    @Test
    void testClearAuthCookies() {
        // Act
        jwtService.clearAuthCookies(mockResponse);

        // Retrieve all cookies set on the response
        Collection<String> setCookieHeaders = ((MockHttpServletResponse) mockResponse).getHeaders("Set-Cookie");
        boolean accessTokenFound = false, refreshTokenFound = false;

        // Assert
        for (String header : setCookieHeaders) {
            if (header.contains(SessionUtils.ACCESS_TOKEN_NAME)) {
                accessTokenFound = true;
                assertTrue(header.contains("HttpOnly"));
                assertTrue(header.contains("Path=/"));
                assertTrue(header.contains("Max-Age=0"));
                assertTrue(header.contains("Secure"));
            }
            if (header.contains(SessionUtils.REFRESH_TOKEN_NAME)) {
                refreshTokenFound = true;
                assertTrue(header.contains("HttpOnly"));
                assertTrue(header.contains("Path=/"));
                assertTrue(header.contains("Max-Age=0"));
                assertTrue(header.contains("Secure"));
            }
        }

        assertTrue(accessTokenFound);
        assertTrue(refreshTokenFound);
    }

    // ------------------------------------

    @Test
    void testExtractAccessToken_Success() {
        // Arrange
        Cookie[] cookies = {new Cookie(SessionUtils.ACCESS_TOKEN_NAME, "sampleToken")};
        when(mockRequest.getCookies()).thenReturn(cookies);

        // Act
        String token = jwtService.extractAccessToken(mockRequest);

        // Assert
        assertEquals("sampleToken", token);
    }

    @Test
    void testExtractAccessToken_NoCookies() {
        // Arrange
        when(mockRequest.getCookies()).thenReturn(null);

        // Act
        String token = jwtService.extractAccessToken(mockRequest);

        // Assert
        assertNull(token);
    }

    // ------------------------------------

    @Test
    void testExtractRefreshToken_Success() {
        // Arrange
        Cookie[] cookies = {new Cookie(SessionUtils.REFRESH_TOKEN_NAME, "sampleToken")};
        when(mockRequest.getCookies()).thenReturn(cookies);

        // Act
        String token = jwtService.extractRefreshToken(mockRequest);

        // Assert
        assertEquals("sampleToken", token);
    }

    @Test
    void testExtractRefreshToken_NoCookies() {
        // Arrange
        when(mockRequest.getCookies()).thenReturn(null);

        // Act
        String token = jwtService.extractRefreshToken(mockRequest);

        // Assert
        assertNull(token);
    }

    // ------------------------------------

    @Test
    void testValidateAccessToken_ValidToken() {
        // Act & Assert
        assertDoesNotThrow(() -> jwtService.validateAccessToken(validAccessToken));
    }

    @Test
    void testValidateAccessToken_InvalidToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.validateAccessToken(invalidToken));
    }

    @Test
    void testValidateAccessToken_ExpiredToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.validateAccessToken(expiredAccessToken));
    }

    // ------------------------------------

    @Test
    void testValidateRefreshToken_ValidToken() {
        // Arrange
        when(refreshTokenService.isBlacklisted(tokenId)).thenReturn(false);
        when(refreshTokenService.existsRefreshToken(tokenId, userId)).thenReturn(true);

        // Act & Assert
        assertDoesNotThrow(() -> jwtService.validateRefreshToken(validRefreshToken));

        verify(refreshTokenService).isBlacklisted(tokenId);
        verify(refreshTokenService).existsRefreshToken(tokenId, userId);
    }

    @Test
    void testValidateRefreshToken_InvalidToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.validateRefreshToken(invalidToken));
    }

    @Test
    void testValidateRefreshToken_ExpiredToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.validateRefreshToken(expiredRefreshToken));
    }

    @Test
    void testValidateRefreshToken_TokenBlacklisted() {
        // Arrange
        when(refreshTokenService.isBlacklisted(tokenId)).thenReturn(true);
        doNothing().when(refreshTokenService).deleteUserRefreshTokens(userId);

        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.validateRefreshToken(validRefreshToken));

        verify(refreshTokenService).isBlacklisted(tokenId);
        verify(refreshTokenService).deleteUserRefreshTokens(userId);
        verify(refreshTokenService, never()).existsRefreshToken(any(), any());
    }

    @Test
    void testValidateRefreshToken_TokenNotFound() {
        // Arrange
        when(refreshTokenService.isBlacklisted(tokenId)).thenReturn(false);
        when(refreshTokenService.existsRefreshToken(tokenId, userId)).thenReturn(false);

        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.validateRefreshToken(validRefreshToken));

        verify(refreshTokenService).isBlacklisted(tokenId);
        verify(refreshTokenService).existsRefreshToken(tokenId, userId);
        verify(refreshTokenService, never()).deleteUserRefreshTokens(any());
    }

    // ------------------------------------

    @Test
    void testExtractUserIdFromToken_ValidAccessToken() {
        // Act
        UUID response = jwtService.extractUserIdFromToken(validAccessToken, SessionUtils.ACCESS_TOKEN_NAME);

        // Assert
        assertEquals(userId, response);
    }

    @Test
    void testExtractUserIdFromToken_InvalidAccessToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> {
            jwtService.extractUserIdFromToken(invalidToken, SessionUtils.ACCESS_TOKEN_NAME);
        });
    }

    @Test
    void testExtractUserIdFromToken_ValidRefreshToken() {
        // Act
        UUID response = jwtService.extractUserIdFromToken(validRefreshToken, SessionUtils.REFRESH_TOKEN_NAME);

        // Assert
        assertEquals(userId, response);
    }

    @Test
    void testExtractUserIdFromToken_InvalidRefreshToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> {
            jwtService.extractUserIdFromToken(invalidToken, SessionUtils.REFRESH_TOKEN_NAME);
        });
    }

    // ------------------------------------

    @Test
    void testExtractRefreshTokenId_ValidToken() {
        // Act
        UUID refreshTokenId = jwtService.extractRefreshTokenId(validRefreshToken);

        // Assert
        assertEquals(tokenId, refreshTokenId);
    }

    @Test
    void testExtractRefreshTokenId_InvalidToken() {
        // Act & Assert
        assertThrows(JwtTokenValidationException.class, () -> jwtService.extractRefreshTokenId(invalidToken));
    }

}
