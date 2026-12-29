package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.model.Password;
import com.mariuszilinskas.streamix.accounts.user.repository.PasswordRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordServiceImplTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final String STORED_HASH = "stored-password-hash";
    private static final String CURRENT_PASSWORD = "Password1!";
    private static final String WRONG_PASSWORD = "WrongPassword1!";

    @Mock
    private PasswordRepository passwordRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private PasswordServiceImpl passwordService;
    private Password password;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        passwordService = new PasswordServiceImpl(passwordRepository, passwordEncoder, clock);
        password = new Password(USER_ID, NOW.minusSeconds(1));
        password.updatePasswordHash(STORED_HASH, NOW.minusSeconds(1));
    }

    @Test
    void storesTheSuppliedHashDuringPasswordSetup() {
        passwordService.setupPassword(USER_ID, STORED_HASH);

        var captor = ArgumentCaptor.forClass(Password.class);
        verify(passwordRepository).saveAndFlush(captor.capture());
        Password savedPassword = captor.getValue();
        assertEquals(USER_ID, savedPassword.getUserId());
        assertEquals(STORED_HASH, savedPassword.getPasswordHash());
        assertEquals(NOW, savedPassword.getUpdatedAt());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void translatesDuplicatePasswordSetup() {
        when(passwordRepository.saveAndFlush(any(Password.class))).thenThrow(DataIntegrityViolationException.class);

        assertThrows(EntityExistsException.class, () -> passwordService.setupPassword(USER_ID, STORED_HASH));
    }

    @Test
    void rejectsVerificationWhenThePasswordIsMissing() {
        var request = new PasswordVerificationRequest(USER_ID, CURRENT_PASSWORD);
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.empty());

        assertThrows(CredentialsValidationException.class, () -> passwordService.verifyPassword(request));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void locksThePasswordForFifteenMinutesAfterFiveFailedAttempts() {
        var request = new PasswordVerificationRequest(USER_ID, WRONG_PASSWORD);
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(WRONG_PASSWORD, STORED_HASH)).thenReturn(false);

        for (int attempt = 1; attempt < 5; attempt++) {
            assertThrows(CredentialsValidationException.class, () -> passwordService.verifyPassword(request));
            assertEquals(attempt, password.getIncorrectEntries());
            assertNull(password.getLockedUntil());
        }

        assertThrows(CredentialsValidationException.class, () -> passwordService.verifyPassword(request));

        assertEquals(5, password.getIncorrectEntries());
        assertEquals(NOW.plusSeconds(900), password.getLockedUntil());
    }

    @Test
    void rejectsAnActiveLockoutBeforeCheckingTheHash() {
        var request = new PasswordVerificationRequest(USER_ID, CURRENT_PASSWORD);
        password.recordFailedAttempt(NOW.minusSeconds(1));
        Instant lockedUntil = NOW.plusSeconds(1);
        password.lockUntil(lockedUntil, NOW.minusSeconds(1));
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));

        assertThrows(CredentialsValidationException.class, () -> passwordService.verifyPassword(request));

        assertEquals(1, password.getIncorrectEntries());
        assertEquals(lockedUntil, password.getLockedUntil());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void refreshesTheHashAndClearsFailedAttemptsOnSuccessAtLockoutExpiry() {
        var request = new PasswordVerificationRequest(USER_ID, CURRENT_PASSWORD);
        password.recordFailedAttempt(NOW.minusSeconds(1));
        password.lockUntil(NOW, NOW.minusSeconds(1));
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(CURRENT_PASSWORD, STORED_HASH)).thenReturn(true);
        when(passwordEncoder.encode(CURRENT_PASSWORD)).thenReturn("replacement-password-hash");

        passwordService.verifyPassword(request);

        assertEquals("replacement-password-hash", password.getPasswordHash());
        assertEquals(0, password.getIncorrectEntries());
        assertNull(password.getLockedUntil());
        assertEquals(NOW, password.getUpdatedAt());
    }

    @Test
    void locksThePasswordAgainAfterAFailedAttemptAtLockoutExpiry() {
        var request = new PasswordVerificationRequest(USER_ID, WRONG_PASSWORD);
        for (int attempt = 0; attempt < 5; attempt++) {
            password.recordFailedAttempt(NOW.minusSeconds(900));
        }
        password.lockUntil(NOW, NOW.minusSeconds(900));
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(WRONG_PASSWORD, STORED_HASH)).thenReturn(false);

        assertThrows(CredentialsValidationException.class, () -> passwordService.verifyPassword(request));

        assertEquals(6, password.getIncorrectEntries());
        assertEquals(NOW.plusSeconds(900), password.getLockedUntil());
    }

}
