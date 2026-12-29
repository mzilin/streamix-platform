package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.util.SessionUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.*;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RefreshTokenServiceImplTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    @InjectMocks
    private RefreshTokenServiceImpl refreshTokenService;

    private final UUID tokenId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    private String activeKey() {
        return "refresh:" + userId + ":" + tokenId;
    }

    private String blacklistKey() {
        return "blacklist:" + tokenId;
    }

    // ------------------------------------

    @Test
    void testCreateRefreshToken_Success() {
        // Arrange
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        ArgumentCaptor<Duration> durationCaptor = ArgumentCaptor.forClass(Duration.class);

        // Act
        refreshTokenService.createRefreshToken(tokenId, userId);

        // Assert
        verify(valueOps).set(eq(activeKey()), eq("1"), durationCaptor.capture());
        assertEquals(Duration.ofMillis(SessionUtils.REFRESH_TOKEN_EXPIRATION_MILLIS), durationCaptor.getValue());
    }

    // ------------------------------------

    @Test
    void testExistsRefreshToken_True() {
        // Arrange
        when(redisTemplate.hasKey(activeKey())).thenReturn(true);

        // Act & Assert
        assertTrue(refreshTokenService.existsRefreshToken(tokenId, userId));
        verify(redisTemplate).hasKey(activeKey());
    }

    @Test
    void testExistsRefreshToken_False() {
        // Arrange
        when(redisTemplate.hasKey(activeKey())).thenReturn(false);

        // Act & Assert
        assertFalse(refreshTokenService.existsRefreshToken(tokenId, userId));
        verify(redisTemplate).hasKey(activeKey());
    }

    // ------------------------------------

    @Test
    void testIsBlacklisted_True() {
        // Arrange
        when(redisTemplate.hasKey(blacklistKey())).thenReturn(true);

        // Act & Assert
        assertTrue(refreshTokenService.isBlacklisted(tokenId));
        verify(redisTemplate).hasKey(blacklistKey());
    }

    @Test
    void testIsBlacklisted_False() {
        // Arrange
        when(redisTemplate.hasKey(blacklistKey())).thenReturn(false);

        // Act & Assert
        assertFalse(refreshTokenService.isBlacklisted(tokenId));
        verify(redisTemplate).hasKey(blacklistKey());
    }

    // ------------------------------------

    @Test
    @SuppressWarnings("unchecked")
    void testRotateRefreshToken_ExecutesTransaction() {
        // Arrange
        UUID newTokenId = UUID.randomUUID();
        when(redisTemplate.execute(any(SessionCallback.class))).thenReturn(List.of(1L, "OK", "OK"));

        // Act
        refreshTokenService.rotateRefreshToken(tokenId, newTokenId, userId);

        // Assert
        verify(redisTemplate).execute(any(SessionCallback.class));
    }

    // ------------------------------------

    @Test
    void testDeleteRefreshToken_Success() {
        // Act
        refreshTokenService.deleteRefreshToken(tokenId, userId);

        // Assert
        verify(redisTemplate).delete(activeKey());
    }

    // ------------------------------------

    @Test
    void testDeleteUserRefreshTokens_DeletesMatchingKeys() {
        // Arrange
        String key1 = "refresh:" + userId + ":" + UUID.randomUUID();
        String key2 = "refresh:" + userId + ":" + UUID.randomUUID();

        Cursor<String> mockCursor = mock(Cursor.class);
        when(redisTemplate.scan(any(ScanOptions.class))).thenReturn(mockCursor);
        when(mockCursor.hasNext()).thenReturn(true, true, false);
        when(mockCursor.next()).thenReturn(key1, key2);

        // Act
        refreshTokenService.deleteUserRefreshTokens(userId);

        // Assert
        verify(redisTemplate).scan(any(ScanOptions.class));
        verify(redisTemplate).delete(argThat((Collection<String> keys) -> keys.containsAll(List.of(key1, key2))));
    }

    @Test
    void testDeleteUserRefreshTokens_NoKeys_DoesNotDelete() {
        // Arrange
        Cursor<String> mockCursor = mock(Cursor.class);
        when(redisTemplate.scan(any(ScanOptions.class))).thenReturn(mockCursor);
        when(mockCursor.hasNext()).thenReturn(false);

        // Act
        refreshTokenService.deleteUserRefreshTokens(userId);

        // Assert
        verify(redisTemplate).scan(any(ScanOptions.class));
        verify(redisTemplate, never()).delete(anyCollection());
    }

}
