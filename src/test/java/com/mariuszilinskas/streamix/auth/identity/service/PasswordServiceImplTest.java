package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.UserGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordRecoveryRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordResetRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordUpdateRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.UserResponse;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.identity.exception.ResetTokenValidationException;
import com.mariuszilinskas.streamix.auth.identity.exception.UserRetrievalException;
import com.mariuszilinskas.streamix.auth.identity.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.model.Password;
import com.mariuszilinskas.streamix.auth.identity.model.UserRole;
import com.mariuszilinskas.streamix.auth.identity.model.UserStatus;
import com.mariuszilinskas.streamix.auth.identity.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.auth.identity.repository.PasswordRepository;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordServiceImplTest {

    @Mock
    private UserService userService;
    @Mock
    private PasswordRepository passwordRepository;
    @Mock
    private ResetTokenService resetTokenService;
    @Mock
    private RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    @Mock
    private MaskingService maskingService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private FieldEncryptionService fieldEncryptionService;
    @Mock
    private UserGrpcClient userGrpcClient;

    private PasswordServiceImpl passwordService;
    private UUID userId;
    private Instant now;
    private Password password;
    private String storedHash;
    private String currentPassword;
    private String newPassword;
    private String newHash;
    private PasswordRecoveryRequest recoveryRequest;
    private RabbitMqProperties rabbitMqProperties;

    @BeforeEach
    void setUp() {
        now = Instant.parse("2026-01-01T00:00:00Z");
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        storedHash = "stored-password-hash";
        currentPassword = "Password1!";
        newPassword = "Password2!";
        newHash = "replacement-password-hash";
        password = new Password(userId, now.minusSeconds(1));
        password.updatePasswordHash(storedHash, now.minusSeconds(1));
        recoveryRequest = new PasswordRecoveryRequest("user@example.com");
        var routingKeys = new RabbitMqProperties.RoutingKeys("emails");
        rabbitMqProperties = new RabbitMqProperties("streamix", routingKeys);
        passwordService = new PasswordServiceImpl(
                userService,
                passwordRepository,
                resetTokenService,
                rabbitMqOutboxService,
                rabbitMqProperties,
                maskingService,
                passwordEncoder,
                fieldEncryptionService,
                userGrpcClient,
                clock
        );
    }

    @Test
    void storesTheSuppliedHashDuringPasswordSetup() {
        // Act
        passwordService.setupPassword(userId, storedHash);

        // Assert
        var captor = ArgumentCaptor.forClass(Password.class);
        verify(passwordRepository).saveAndFlush(captor.capture());
        Password savedPassword = captor.getValue();
        assertEquals(userId, savedPassword.getUserId());
        assertEquals(storedHash, savedPassword.getPasswordHash());
        assertEquals(now, savedPassword.getUpdatedAt());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void translatesDuplicatePasswordSetup() {
        // Arrange
        when(passwordRepository.saveAndFlush(any(Password.class)))
                .thenThrow(DataIntegrityViolationException.class);

        // Act & Assert
        assertThrows(
                EntityExistsException.class,
                () -> passwordService.setupPassword(userId, storedHash)
        );
    }

    @Test
    void verifiesPasswordAndRefreshesTheHash() {
        // Arrange
        var request = new PasswordVerificationRequest(userId, currentPassword);
        password.recordFailedAttempt(now.minusSeconds(1));
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(currentPassword, storedHash)).thenReturn(true);
        when(passwordEncoder.encode(currentPassword)).thenReturn(newHash);

        // Act
        passwordService.verifyPassword(request);

        // Assert
        assertEquals(newHash, password.getPasswordHash());
        assertEquals(0, password.getIncorrectEntries());
        assertEquals(now, password.getUpdatedAt());
    }

    @Test
    void recordsAnIncorrectPasswordAndLocksAtTheAttemptLimit() {
        // Arrange
        var request = new PasswordVerificationRequest(userId, "WrongPassword1!");
        for (int attempt = 1; attempt < IdentityUtils.MAX_FAILED_ATTEMPTS; attempt++) {
            password.recordFailedAttempt(now.minusSeconds(1));
        }
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(request.password(), storedHash)).thenReturn(false);

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> passwordService.verifyPassword(request)
        );

        // Assert
        assertEquals(IdentityUtils.MAX_FAILED_ATTEMPTS, password.getIncorrectEntries());
        assertEquals(now.plus(IdentityUtils.LOCKOUT_DURATION), password.getLockedUntil());
        assertEquals(storedHash, password.getPasswordHash());
    }

    @Test
    void rejectsVerificationWhenThePasswordIsMissing() {
        // Arrange
        var request = new PasswordVerificationRequest(userId, currentPassword);
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> passwordService.verifyPassword(request)
        );

        // Assert
        verifyNoInteractions(passwordEncoder);
    }

    @ParameterizedTest
    @EnumSource(names = {"PENDING", "ACTIVE"})
    void queuesAnEncryptedPasswordRecoveryEmail(UserStatus status) {
        // Arrange
        String rawToken = "ab".repeat(32);
        var roles = List.of(UserRole.USER);
        var authDetails = new AuthDetails(userId, roles, List.of(), status);
        var user = new UserResponse("Alex", "Smith", recoveryRequest.email());
        var email = new PasswordResetEmailRequested(
                userId,
                "encrypted-first-name",
                "encrypted-email",
                "encrypted-reset-token"
        );
        when(userService.getUserAuthDetailsWithEmail(recoveryRequest.email()))
                .thenReturn(authDetails);
        when(userGrpcClient.getUser(userId)).thenReturn(user);
        when(resetTokenService.createResetToken(userId)).thenReturn(rawToken);
        when(fieldEncryptionService.encrypt(user.firstName())).thenReturn(email.firstName());
        when(fieldEncryptionService.encrypt(user.email())).thenReturn(email.email());
        when(fieldEncryptionService.encrypt(rawToken)).thenReturn(email.resetToken());

        // Act
        passwordService.requestPasswordRecovery(recoveryRequest);

        // Assert
        verify(rabbitMqOutboxService).save(
                userId,
                PasswordResetEmailRequested.class.getSimpleName(),
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                email
        );
    }

    @Test
    void skipsPasswordRecoveryForAnUnknownUser() {
        // Arrange
        when(userService.getUserAuthDetailsWithEmail(recoveryRequest.email()))
                .thenThrow(CredentialsValidationException.class);

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> passwordService.requestPasswordRecovery(recoveryRequest)
        );

        // Assert
        verifyNoInteractions(userGrpcClient, resetTokenService, rabbitMqOutboxService);
    }

    @ParameterizedTest
    @EnumSource(names = {"INACTIVE", "LOCKED", "SUSPENDED"})
    void skipsPasswordRecoveryForABlockedUser(UserStatus status) {
        // Arrange
        var user = new AuthDetails(userId, List.of(), List.of(), status);
        when(userService.getUserAuthDetailsWithEmail(recoveryRequest.email())).thenReturn(user);

        // Act & Assert
        assertThrows(
                UserStatusAccessException.class,
                () -> passwordService.requestPasswordRecovery(recoveryRequest)
        );

        // Assert
        verifyNoInteractions(userGrpcClient, resetTokenService, rabbitMqOutboxService);
    }

    @Test
    void skipsTokenCreationWhenTheAccountLookupFails() {
        // Arrange
        var authDetails = new AuthDetails(userId, List.of(), List.of(), UserStatus.ACTIVE);
        when(userService.getUserAuthDetailsWithEmail(recoveryRequest.email()))
                .thenReturn(authDetails);
        when(userGrpcClient.getUser(userId)).thenThrow(UserRetrievalException.class);

        // Act & Assert
        assertThrows(
                UserRetrievalException.class,
                () -> passwordService.requestPasswordRecovery(recoveryRequest)
        );

        // Assert
        verifyNoInteractions(resetTokenService, rabbitMqOutboxService);
    }

    @Test
    void resetsThePasswordForTheConsumedTokenOwner() {
        // Arrange
        var request = new PasswordResetRequest(newPassword, "ab".repeat(32));
        when(resetTokenService.consumeResetToken(request.resetToken())).thenReturn(userId);
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(password));
        when(passwordEncoder.encode(newPassword)).thenReturn(newHash);

        // Act
        passwordService.resetPassword(request);

        // Assert
        verify(passwordRepository).save(password);
        assertEquals(newHash, password.getPasswordHash());
        assertEquals(now, password.getUpdatedAt());
    }

    @Test
    void rejectsPasswordResetWhenTokenConsumptionFails() {
        // Arrange
        var request = new PasswordResetRequest(newPassword, "ab".repeat(32));
        when(resetTokenService.consumeResetToken(request.resetToken()))
                .thenThrow(ResetTokenValidationException.class);

        // Act & Assert
        assertThrows(
                ResetTokenValidationException.class,
                () -> passwordService.resetPassword(request)
        );

        // Assert
        verifyNoInteractions(passwordRepository, passwordEncoder);
    }

    @Test
    void updatesPasswordAfterVerifyingTheCurrentPassword() {
        // Arrange
        var request = new PasswordUpdateRequest(currentPassword, newPassword);
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(currentPassword, storedHash)).thenReturn(true);
        when(passwordEncoder.encode(newPassword)).thenReturn(newHash);

        // Act
        passwordService.updatePassword(userId, request);

        // Assert
        assertEquals(newHash, password.getPasswordHash());
        assertEquals(now, password.getUpdatedAt());
    }

    @Test
    void rejectsPasswordUpdateWithTheWrongCurrentPassword() {
        // Arrange
        var request = new PasswordUpdateRequest("WrongPassword1!", newPassword);
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.of(password));
        when(passwordEncoder.matches(request.currentPassword(), storedHash)).thenReturn(false);

        // Act & Assert
        assertThrows(
                CredentialsValidationException.class,
                () -> passwordService.updatePassword(userId, request)
        );

        // Assert
        assertEquals(storedHash, password.getPasswordHash());
        assertEquals(1, password.getIncorrectEntries());
    }

    @Test
    void rejectsPasswordUpdateWhenThePasswordIsMissing() {
        // Arrange
        var request = new PasswordUpdateRequest(currentPassword, newPassword);
        when(passwordRepository.findByUserIdForUpdate(userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> passwordService.updatePassword(userId, request)
        );

        // Assert
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void deletesPasswordsForTheUser() {
        // Act
        passwordService.deleteUserPasswords(userId);

        // Assert
        verify(passwordRepository).deleteByUserId(userId);
    }
}
