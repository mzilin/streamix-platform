package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.exception.ResetTokenValidationException;
import com.mariuszilinskas.streamix.auth.identity.model.ResetToken;
import com.mariuszilinskas.streamix.auth.identity.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
import com.mariuszilinskas.streamix.auth.identity.util.TokenHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResetTokenServiceImplTest {

    @Mock
    private ResetTokenRepository resetTokenRepository;
    @Mock
    private TokenGenerationService tokenGenerationService;

    private ResetTokenServiceImpl resetTokenService;
    private UUID userId;
    private Instant now;
    private Instant expiryDate;
    private String rawToken;
    private String tokenHash;

    @BeforeEach
    void setUp() {
        now = Instant.parse("2026-01-01T00:00:00Z");
        expiryDate = now.plus(IdentityUtils.RESET_TOKEN_TTL);
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        resetTokenService = new ResetTokenServiceImpl(
                resetTokenRepository,
                tokenGenerationService,
                clock
        );
        userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        rawToken = "ab".repeat(32);
        tokenHash = TokenHasher.hash(rawToken);
    }

    @Test
    void createsATokenAndStoresItsHash() {
        // Arrange
        when(resetTokenRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(tokenGenerationService.generateToken()).thenReturn(rawToken);

        // Act
        String issuedToken = resetTokenService.createResetToken(userId);

        // Assert
        var captor = ArgumentCaptor.forClass(ResetToken.class);
        verify(resetTokenRepository).save(captor.capture());
        ResetToken savedToken = captor.getValue();
        assertEquals(rawToken, issuedToken);
        assertEquals(userId, savedToken.getUserId());
        assertEquals(tokenHash, savedToken.getTokenHash());
        assertEquals(expiryDate, savedToken.getExpiryDate());
    }

    @Test
    void rotatesAnExistingTokenAndRenewsItsExpiry() {
        // Arrange
        var storedToken = new ResetToken(userId, TokenHasher.hash("0".repeat(64)), now);
        ReflectionTestUtils.setField(storedToken, "id", userId);
        when(resetTokenRepository.findByUserId(userId)).thenReturn(Optional.of(storedToken));
        when(tokenGenerationService.generateToken()).thenReturn(rawToken);

        // Act
        String issuedToken = resetTokenService.createResetToken(userId);

        // Assert
        verify(resetTokenRepository).save(storedToken);
        assertEquals(rawToken, issuedToken);
        assertEquals(tokenHash, storedToken.getTokenHash());
        assertEquals(expiryDate, storedToken.getExpiryDate());
    }

    @Test
    void consumesAValidTokenByHash() {
        // Arrange
        var storedToken = new ResetToken(userId, tokenHash, expiryDate);
        when(resetTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(storedToken));

        // Act
        UUID tokenOwner = resetTokenService.consumeResetToken(rawToken);

        // Assert
        assertEquals(userId, tokenOwner);
        verify(resetTokenRepository).delete(storedToken);
    }

    @Test
    void rejectsAnUnknownToken() {
        // Arrange
        when(resetTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResetTokenValidationException.class,
                () -> resetTokenService.consumeResetToken(rawToken)
        );

        // Assert
        verify(resetTokenRepository, never()).delete(any(ResetToken.class));
    }

    @Test
    void rejectsATokenAtItsExpiryTime() {
        // Arrange
        var expiredToken = new ResetToken(userId, tokenHash, now);
        when(resetTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(expiredToken));

        // Act & Assert
        assertThrows(
                ResetTokenValidationException.class,
                () -> resetTokenService.consumeResetToken(rawToken)
        );

        // Assert
        verify(resetTokenRepository, never()).delete(any(ResetToken.class));
    }

    @Test
    void deletesUserResetTokens() {
        // Act
        resetTokenService.deleteUserResetTokens(userId);

        // Assert
        verify(resetTokenRepository).deleteByUserId(userId);
    }
}
