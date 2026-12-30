package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordRecoveryRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordResetRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordUpdateRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.ResetTokenValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.accounts.user.model.Password;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.PasswordRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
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
    private static final String NEW_PASSWORD = "NewPassword2!";
    private static final String NEW_HASH = "replacement-password-hash";
    private static final String RAW_TOKEN = "a".repeat(64);
    private static final String EMAIL = "user@example.com";
    private static final String EMAIL_HASH = "email-hash";
    private static final String EXCHANGE = "streamix";
    private static final String ROUTING_KEY = "platform-emails.routing-key";

    @Mock
    private PasswordRepository passwordRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserRepository userRepository;
    @Mock
    private ResetTokenService resetTokenService;
    @Mock
    private TokenGenerationService tokenGenerationService;
    @Mock
    private UserRabbitMqOutboxService rabbitMqOutboxService;
    @Mock
    private MaskingService maskingService;
    @Mock
    private DeterministicHashService deterministicHashService;
    @Mock
    private FieldEncryptionService fieldEncryptionService;

    private PasswordServiceImpl passwordService;
    private Password password;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        var rabbitMqProperties = new RabbitMqProperties(EXCHANGE, new RabbitMqProperties.RoutingKeys(ROUTING_KEY));
        passwordService = new PasswordServiceImpl(
            passwordRepository,
            passwordEncoder,
            clock,
            userRepository,
            resetTokenService,
            tokenGenerationService,
            rabbitMqOutboxService,
            rabbitMqProperties,
            maskingService,
            deterministicHashService,
            fieldEncryptionService);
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

    @Test
    void rotatesTheResetTokenAndQueuesTheEncryptedRecoveryEmail() {
        // Arrange
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        when(userRepository.findByEmailHash(EMAIL_HASH)).thenReturn(Optional.of(recoveryUser()));
        when(tokenGenerationService.generateToken()).thenReturn(RAW_TOKEN);
        when(fieldEncryptionService.encrypt(RAW_TOKEN)).thenReturn("encrypted-token");

        // Act
        passwordService.requestPasswordRecovery(new PasswordRecoveryRequest(" USER@EXAMPLE.COM "));

        // Assert
        var order = inOrder(fieldEncryptionService, resetTokenService, rabbitMqOutboxService);
        order.verify(fieldEncryptionService).encrypt(RAW_TOKEN);
        order.verify(resetTokenService).rotateResetToken(USER_ID, RAW_TOKEN);
        order.verify(rabbitMqOutboxService)
                .save(
                        USER_ID,
                        PasswordResetEmailRequested.EVENT_TYPE,
                        EXCHANGE,
                        ROUTING_KEY,
                        new PasswordResetEmailRequested(
                            USER_ID,
                            "encrypted-first-name",
                            "encrypted-email",
                            "encrypted-token"));
    }

    @Test
    void rejectsRecoveryForABlockedAccount() {
        // Arrange
        User user = recoveryUser();
        user.suspendUser(NOW);
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        when(userRepository.findByEmailHash(EMAIL_HASH)).thenReturn(Optional.of(user));

        // Act & Assert
        var request = new PasswordRecoveryRequest(EMAIL);
        assertThrows(UserStatusAccessException.class, () -> passwordService.requestPasswordRecovery(request));
        verifyNoInteractions(tokenGenerationService, resetTokenService, rabbitMqOutboxService);
    }

    @Test
    void consumesTheResetTokenBeforeReplacingThePassword() {
        // Arrange
        password.recordFailedAttempt(NOW.minusSeconds(1));
        password.lockUntil(NOW.plusSeconds(60), NOW.minusSeconds(1));
        when(resetTokenService.consumeResetToken(RAW_TOKEN)).thenReturn(USER_ID);
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(NEW_HASH);

        // Act
        passwordService.resetPassword(new PasswordResetRequest(NEW_PASSWORD, RAW_TOKEN));

        // Assert
        var order = inOrder(resetTokenService, passwordRepository);
        order.verify(resetTokenService).consumeResetToken(RAW_TOKEN);
        order.verify(passwordRepository).findByUserIdForUpdate(USER_ID);
        order.verify(passwordRepository).save(password);
        assertEquals(NEW_HASH, password.getPasswordHash());
        assertEquals(0, password.getIncorrectEntries());
        assertNull(password.getLockedUntil());
    }

    @Test
    void leavesThePasswordUntouchedIfTheResetTokenCannotBeConsumed() {
        // Arrange
        when(resetTokenService.consumeResetToken(RAW_TOKEN)).thenThrow(ResetTokenValidationException.class);

        // Act & Assert
        var request = new PasswordResetRequest(NEW_PASSWORD, RAW_TOKEN);
        assertThrows(ResetTokenValidationException.class, () -> passwordService.resetPassword(request));
        verifyNoInteractions(passwordRepository, passwordEncoder);
    }

    @Test
    void changesThePasswordAfterCheckingTheCurrentPassword() {
        // Arrange
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(CURRENT_PASSWORD, STORED_HASH)).thenReturn(true);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(NEW_HASH);

        // Act
        passwordService.updatePassword(USER_ID, new PasswordUpdateRequest(CURRENT_PASSWORD, NEW_PASSWORD));

        // Assert
        assertEquals(NEW_HASH, password.getPasswordHash());
    }

    @Test
    void recordsTheFailedAttemptWhenTheCurrentPasswordIsIncorrect() {
        // Arrange
        when(passwordRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(WRONG_PASSWORD, STORED_HASH)).thenReturn(false);

        // Act & Assert
        var request = new PasswordUpdateRequest(WRONG_PASSWORD, NEW_PASSWORD);
        assertThrows(CredentialsValidationException.class, () -> passwordService.updatePassword(USER_ID, request));
        assertEquals(1, password.getIncorrectEntries());
        assertEquals(STORED_HASH, password.getPasswordHash());
        verify(passwordEncoder, never()).encode(any());
    }

    private User recoveryUser() {
        return new User(
            USER_ID,
            UUID.randomUUID(),
            "encrypted-first-name",
            "encrypted-last-name",
            "encrypted-email",
            EMAIL_HASH,
            "GB",
            NOW);
    }

}
