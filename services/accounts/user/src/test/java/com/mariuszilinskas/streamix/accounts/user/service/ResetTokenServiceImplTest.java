package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.exception.ResetTokenValidationException;
import com.mariuszilinskas.streamix.accounts.user.model.ResetToken;
import com.mariuszilinskas.streamix.accounts.user.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResetTokenServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final String RAW_TOKEN = "a".repeat(64);

    @Mock
    private ResetTokenRepository repository;

    private ResetTokenServiceImpl resetTokens;
    private UUID userId;
    private String tokenHash;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tokenHash = TokenHasher.hash(RAW_TOKEN);
        resetTokens = new ResetTokenServiceImpl(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void upsertsTheTokenHashWithAFifteenMinuteExpiry() {
        // Act
        resetTokens.rotateResetToken(userId, RAW_TOKEN);

        // Assert
        verify(repository).upsert(any(UUID.class), eq(userId), eq(tokenHash), eq(NOW.plusSeconds(900)));
    }

    @Test
    void consumesAValidTokenAndRejectsItsReuse() {
        // Arrange
        var token = new ResetToken(userId, tokenHash, NOW.plusSeconds(1));
        when(repository.findByTokenHash(tokenHash)).thenReturn(Optional.of(token)).thenReturn(Optional.empty());

        // Act & Assert
        assertEquals(userId, resetTokens.consumeResetToken(RAW_TOKEN));
        assertThrows(ResetTokenValidationException.class, () -> resetTokens.consumeResetToken(RAW_TOKEN));
        verify(repository).delete(token);
    }

    @Test
    void rejectsATokenAtItsExpiryWithoutConsumingIt() {
        // Arrange
        when(repository.findByTokenHash(tokenHash)).thenReturn(Optional.of(new ResetToken(userId, tokenHash, NOW)));

        // Act & Assert
        assertThrows(ResetTokenValidationException.class, () -> resetTokens.consumeResetToken(RAW_TOKEN));
        verify(repository, never()).delete(any(ResetToken.class));
    }

}
