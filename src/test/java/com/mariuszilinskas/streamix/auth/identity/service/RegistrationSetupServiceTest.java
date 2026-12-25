package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.model.Registration;
import com.mariuszilinskas.streamix.auth.identity.model.RegistrationState;
import com.mariuszilinskas.streamix.auth.identity.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.auth.identity.repository.RegistrationRepository;
import com.mariuszilinskas.streamix.auth.identity.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationSetupServiceTest {

    @Mock
    private RegistrationRepository registrationRepository;
    @Mock
    private VerificationTokenRepository verificationTokenRepository;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TokenGenerationService tokenGenerationService;
    @Mock
    private FieldEncryptionService fieldEncryptionService;
    @Mock
    private RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;

    private RegistrationSetupService registrationSetupService;
    private Registration registration;
    private RabbitMqProperties rabbitMqProperties;
    private UUID operationId;
    private UUID userId;
    private Instant now;
    private String passwordHash;
    private String encryptedFirstName;
    private String encryptedEmail;
    private String rawToken;
    private String tokenHash;

    @BeforeEach
    void setUp() {
        now = Instant.parse("2026-01-01T00:00:00Z");
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        operationId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        userId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID registrationId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        passwordHash = "password-hash";
        encryptedFirstName = "encrypted-first-name";
        encryptedEmail = "encrypted-email";
        rawToken = "cd".repeat(32);
        tokenHash = "3985dac9133f8144ae1ab001dd0a29dffdddb1bf14a5f95aa24c8eed2e5bde2c";
        registration = new Registration(
                registrationId,
                encryptedFirstName,
                "encrypted-last-name",
                encryptedEmail,
                "email-hash",
                "US",
                passwordHash,
                now.plus(Duration.ofDays(7)),
                now.minusSeconds(1)
        );
        registration.markAccountCreated(userId, now.minusSeconds(1));
        var routingKeys = new RabbitMqProperties.RoutingKeys("emails");
        rabbitMqProperties = new RabbitMqProperties("streamix", routingKeys);
        registrationSetupService = new RegistrationSetupService(
                clock,
                registrationRepository,
                verificationTokenRepository,
                passwordService,
                tokenGenerationService,
                fieldEncryptionService,
                rabbitMqOutboxService,
                rabbitMqProperties
        );

        when(registrationRepository.lockById(operationId)).thenReturn(Optional.of(registration));
    }

    @Test
    void setsUpCredentialsAndQueuesVerification() {
        // Arrange
        var email = new VerificationEmailRequested(
                userId,
                encryptedFirstName,
                encryptedEmail,
                "encrypted-verification-token"
        );
        when(tokenGenerationService.generateToken()).thenReturn(rawToken);
        when(fieldEncryptionService.encrypt(rawToken)).thenReturn(email.verificationToken());

        // Act
        registrationSetupService.setupAndQueue(operationId);

        // Assert
        var order = inOrder(
                passwordService,
                verificationTokenRepository,
                rabbitMqOutboxService,
                registrationRepository
        );
        order.verify(passwordService).setupPassword(userId, passwordHash);
        order.verify(verificationTokenRepository).upsert(
                userId,
                tokenHash,
                encryptedFirstName,
                encryptedEmail,
                now.plus(Duration.ofHours(24))
        );
        order.verify(rabbitMqOutboxService).save(
                userId,
                VerificationEmailRequested.class.getSimpleName(),
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                email
        );
        order.verify(registrationRepository).save(registration);
        assertEquals(RegistrationState.VERIFICATION_PENDING, registration.getState());
        assertEquals(now, registration.getUpdatedAt());
        assertNull(registration.getPasswordHash());
    }

    @Test
    void skipsRepeatedSetupWhenVerificationIsPending() {
        // Arrange
        registration.markVerificationPending(now.minusSeconds(1));

        // Act
        registrationSetupService.setupAndQueue(operationId);

        // Assert
        verifyNoInteractions(
                passwordService,
                tokenGenerationService,
                verificationTokenRepository,
                rabbitMqOutboxService
        );
        verify(registrationRepository, never()).save(registration);
    }

    @Test
    void stopsVerificationSetupWhenPasswordSetupFails() {
        // Arrange
        doThrow(EntityExistsException.class)
                .when(passwordService).setupPassword(userId, passwordHash);

        // Act & Assert
        assertThrows(
                EntityExistsException.class,
                () -> registrationSetupService.setupAndQueue(operationId)
        );

        // Assert
        verifyNoInteractions(
                tokenGenerationService,
                verificationTokenRepository,
                rabbitMqOutboxService
        );
        verify(registrationRepository, never()).save(registration);
        assertEquals(RegistrationState.ACCOUNT_CREATED, registration.getState());
    }

    @Test
    void skipsTheVerificationEmailWhenTokenStorageFails() {
        // Arrange
        when(tokenGenerationService.generateToken()).thenReturn(rawToken);
        doThrow(DataIntegrityViolationException.class).when(verificationTokenRepository).upsert(
                userId,
                tokenHash,
                encryptedFirstName,
                encryptedEmail,
                now.plus(Duration.ofHours(24))
        );

        // Act & Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> registrationSetupService.setupAndQueue(operationId)
        );

        // Assert
        verify(passwordService).setupPassword(userId, passwordHash);
        verifyNoInteractions(fieldEncryptionService, rabbitMqOutboxService);
        verify(registrationRepository, never()).save(registration);
        assertEquals(RegistrationState.ACCOUNT_CREATED, registration.getState());
    }
}
