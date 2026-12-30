package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.VerificationTokenValidationException;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.model.UserStatus;
import com.mariuszilinskas.streamix.accounts.user.model.VerificationToken;
import com.mariuszilinskas.streamix.accounts.user.properties.KafkaProperties;
import com.mariuszilinskas.streamix.accounts.user.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.VerificationTokenRepository.VerificationEmailSnapshot;
import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserRegistered;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceImplTest {

    private static final String EMAIL = "ada@example.com";
    private static final String EMAIL_HASH = "email-hash";
    private static final String FIRST_NAME = "Ada";
    private static final String LAST_NAME = "Lovelace";
    private static final String COUNTRY = "GB";
    private static final String PASSWORD = "Password1!";
    private static final String PASSWORD_HASH = "password-hash";
    private static final String RAW_TOKEN = "a".repeat(64);
    private static final String ENCRYPTED_FIRST_NAME = "encrypted-first-name";
    private static final String ENCRYPTED_EMAIL = "encrypted-email";
    private static final String ENCRYPTED_TOKEN = "encrypted-token";
    private static final String TOPIC = "streamix.user.registered";
    private static final String EXCHANGE = "streamix";
    private static final String ROUTING_KEY = "platform-emails.routing-key";
    private static final String MESSAGE = "Registration initiated. Check your email.";

    @Mock
    private UserService userService;
    @Mock
    private AccountOutboxService kafkaOutboxService;
    @Mock
    private PlatformTransactionManager transactionManager;
    @Mock
    private TransactionStatus transactionStatus;
    @Mock
    private FieldEncryptionService fieldEncryptionService;
    @Mock
    private DeterministicHashService deterministicHashService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TokenGenerationService tokenGenerationService;
    @Mock
    private VerificationTokenRepository verificationTokenRepository;
    @Mock
    private UserRabbitMqOutboxService rabbitMqOutboxService;

    private RegistrationServiceImpl registrationService;
    private RegistrationRequest request;
    private UUID userId;
    private Instant now;
    private VerificationToken verificationToken;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        now = Instant.parse("2026-01-01T00:00:00Z");
        request = new RegistrationRequest(" Ada ", " Lovelace ", " ADA@EXAMPLE.COM ", PASSWORD, " GB ");
        var kafkaProperties = new KafkaProperties(new KafkaProperties.Topics(TOPIC, null, null), null);
        var rabbitMqProperties = new RabbitMqProperties(EXCHANGE, new RabbitMqProperties.RoutingKeys(ROUTING_KEY));
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        var verificationEmailService = new VerificationEmailService(
            tokenGenerationService,
            fieldEncryptionService,
            verificationTokenRepository,
            rabbitMqOutboxService,
            rabbitMqProperties,
            clock);
        verificationToken = new VerificationToken(
            userId,
            TokenHasher.hash(RAW_TOKEN),
            ENCRYPTED_FIRST_NAME,
            ENCRYPTED_EMAIL,
            now.plusSeconds(60));
        registrationService = new RegistrationServiceImpl(
            userService,
            kafkaOutboxService,
            new TransactionTemplate(transactionManager),
            clock,
            fieldEncryptionService,
            deterministicHashService,
            userRepository,
            kafkaProperties,
            passwordEncoder,
            passwordService,
            verificationEmailService,
            verificationTokenRepository,
            rabbitMqOutboxService,
            rabbitMqProperties);
    }

    @Test
    void createsCredentialsTokenAndBothOutboxEventsInOneTransaction() {
        // Arrange
        arrangeNewRegistration();
        var internalRequest = ArgumentCaptor.forClass(InternalRegistrationRequest.class);

        // Act
        var response = registrationService.register(request);

        // Assert
        assertEquals(MESSAGE, response.message());
        var order = inOrder(
                passwordEncoder,
                transactionManager,
                userService,
                kafkaOutboxService,
                passwordService,
                verificationTokenRepository,
                rabbitMqOutboxService);
        order.verify(passwordEncoder).encode(PASSWORD);
        order.verify(transactionManager).getTransaction(any());
        order.verify(userService).createUser(internalRequest.capture());
        order.verify(kafkaOutboxService).save(eq(userId), eq("UserRegistered"), eq(TOPIC), any(UserRegistered.class));
        order.verify(passwordService).setupPassword(userId, PASSWORD_HASH);
        order.verify(verificationTokenRepository)
                .upsert(
                        userId,
                        TokenHasher.hash(RAW_TOKEN),
                        ENCRYPTED_FIRST_NAME,
                        ENCRYPTED_EMAIL,
                        now.plus(Duration.ofHours(24)));
        order.verify(rabbitMqOutboxService)
                .save(
                        userId,
                        VerificationEmailRequested.EVENT_TYPE,
                        EXCHANGE,
                        ROUTING_KEY,
                        new VerificationEmailRequested(userId, ENCRYPTED_FIRST_NAME, ENCRYPTED_EMAIL, ENCRYPTED_TOKEN));
        order.verify(transactionManager).commit(transactionStatus);
        var submitted = internalRequest.getValue();
        assertNotNull(submitted.registrationId());
        assertEquals(FIRST_NAME, submitted.firstName());
        assertEquals(LAST_NAME, submitted.lastName());
        assertEquals(EMAIL, submitted.email());
        assertEquals(COUNTRY, submitted.country());
    }

    @Test
    void returnsTheGenericResponseWithoutWritingForAnExistingEmail() {
        // Arrange
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        when(userRepository.existsByEmailHash(EMAIL_HASH)).thenReturn(true);

        // Act
        var response = registrationService.register(request);

        // Assert
        assertEquals(MESSAGE, response.message());
        verifyNoInteractions(
                passwordEncoder,
                transactionManager,
                userService,
                passwordService,
                verificationTokenRepository,
                kafkaOutboxService,
                rabbitMqOutboxService);
    }

    @Test
    void returnsTheGenericResponseWhenAConcurrentInsertWins() {
        // Arrange
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        when(userRepository.existsByEmailHash(EMAIL_HASH)).thenReturn(false, true);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(PASSWORD_HASH);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userService.createUser(any())).thenThrow(new DataIntegrityViolationException("Duplicate email"));

        // Act
        var response = registrationService.register(request);

        // Assert
        assertEquals(MESSAGE, response.message());
        var order = inOrder(userService, transactionManager, userRepository);
        order.verify(userService).createUser(any());
        order.verify(transactionManager).rollback(transactionStatus);
        order.verify(userRepository).existsByEmailHash(EMAIL_HASH);
        verifyNoInteractions(passwordService, verificationTokenRepository, kafkaOutboxService, rabbitMqOutboxService);
    }

    @Test
    void replaysTheInternalRegistrationIdWithoutWritingAgain() {
        // Arrange
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        UUID registrationId = UUID.randomUUID();
        var internalRequest = new InternalRegistrationRequest(registrationId, FIRST_NAME, LAST_NAME, EMAIL, COUNTRY);
        var user = new User(
            userId,
            registrationId,
            ENCRYPTED_FIRST_NAME,
            "encrypted-last-name",
            ENCRYPTED_EMAIL,
            EMAIL_HASH,
            COUNTRY,
            now);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.findByRegistrationId(registrationId)).thenReturn(Optional.of(user));

        // Act
        var result = registrationService.registerUser(internalRequest);

        // Assert
        assertEquals(userId, result.response().userId());
        assertFalse(result.created());
        verifyNoInteractions(
                userService,
                passwordService,
                verificationTokenRepository,
                kafkaOutboxService,
                rabbitMqOutboxService);
    }

    @Test
    void rollsBackWhenVerificationEmailCannotBeEnqueued() {
        // Arrange
        arrangeNewRegistration();
        doThrow(new IllegalStateException("Outbox write failed")).when(rabbitMqOutboxService)
                .save(eq(userId), eq(VerificationEmailRequested.EVENT_TYPE), eq(EXCHANGE), eq(ROUTING_KEY), any());

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> registrationService.register(request));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(transactionStatus);
    }

    @Test
    void activatesPendingUserAndQueuesOneWelcomeEmailWhenTheTokenIsReused() {
        // Arrange
        arrangeVerificationSnapshot();
        User user = pendingUser();
        when(verificationTokenRepository.findByTokenHash(verificationToken.getTokenHash())).thenReturn(
                Optional.of(verificationToken)).thenReturn(Optional.empty());
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));

        // Act
        registrationService.verifyEmail(RAW_TOKEN);
        assertThrows(VerificationTokenValidationException.class, () -> registrationService.verifyEmail(RAW_TOKEN));

        // Assert
        assertTrue(user.isEmailVerified());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
        var order = inOrder(verificationTokenRepository, rabbitMqOutboxService, transactionManager);
        order.verify(verificationTokenRepository).delete(verificationToken);
        order.verify(rabbitMqOutboxService)
                .save(
                        userId,
                        WelcomeEmailRequested.EVENT_TYPE,
                        EXCHANGE,
                        ROUTING_KEY,
                        new WelcomeEmailRequested(userId, ENCRYPTED_FIRST_NAME, ENCRYPTED_EMAIL));
        order.verify(transactionManager).commit(transactionStatus);
        order.verify(transactionManager).rollback(transactionStatus);
        verify(rabbitMqOutboxService).save(any(), any(), any(), any(), any());
    }

    @Test
    void verifiesTheEmailWithoutReactivatingASuspendedUser() {
        // Arrange
        arrangeVerificationSnapshot();
        User user = pendingUser();
        user.suspendUser(now.minusSeconds(1));
        when(verificationTokenRepository.findByTokenHash(verificationToken.getTokenHash())).thenReturn(
                Optional.of(verificationToken));
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));

        // Act
        registrationService.verifyEmail(RAW_TOKEN);

        // Assert
        assertTrue(user.isEmailVerified());
        assertEquals(UserStatus.SUSPENDED, user.getStatus());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"too-short", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    void rejectsMalformedVerificationTokens(String token) {
        // Act & Assert
        assertThrows(VerificationTokenValidationException.class, () -> registrationService.verifyEmail(token));
        verifyNoInteractions(verificationTokenRepository, fieldEncryptionService, transactionManager);
    }

    @Test
    void rejectsUnknownOrExpiredTokensBeforeDecrypting() {
        // Arrange
        when(verificationTokenRepository.findUnexpiredEmail(verificationToken.getTokenHash(), now)).thenReturn(
                Optional.empty());

        // Act & Assert
        assertThrows(VerificationTokenValidationException.class, () -> registrationService.verifyEmail(RAW_TOKEN));
        verifyNoInteractions(fieldEncryptionService, transactionManager, userRepository, rabbitMqOutboxService);
    }

    @Test
    void rejectsATokenThatExpiresBeforeTheLockIsAcquired() {
        // Arrange
        arrangeVerificationSnapshot();
        verificationToken.rotate(verificationToken.getTokenHash(), ENCRYPTED_FIRST_NAME, ENCRYPTED_EMAIL, now);
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(pendingUser()));
        when(verificationTokenRepository.findByTokenHash(verificationToken.getTokenHash())).thenReturn(
                Optional.of(verificationToken));

        // Act & Assert
        assertThrows(VerificationTokenValidationException.class, () -> registrationService.verifyEmail(RAW_TOKEN));
        verify(verificationTokenRepository, never()).delete(any(VerificationToken.class));
        verifyNoInteractions(rabbitMqOutboxService);
    }

    @Test
    void rejectsATokenForAnEmailThatHasBeenReplaced() {
        // Arrange
        arrangeVerificationSnapshot();
        User user = pendingUser();
        user.changeEmail("encrypted-replacement-email", "replacement-email-hash", now);
        when(verificationTokenRepository.findByTokenHash(verificationToken.getTokenHash())).thenReturn(
                Optional.of(verificationToken));
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));

        // Act & Assert
        assertThrows(VerificationTokenValidationException.class, () -> registrationService.verifyEmail(RAW_TOKEN));
        assertFalse(user.isEmailVerified());
        assertEquals(UserStatus.PENDING, user.getStatus());
        verify(verificationTokenRepository, never()).delete(any(VerificationToken.class));
        verifyNoInteractions(rabbitMqOutboxService);
    }

    @Test
    void rejectsAPreviousLinkAfterTheTokenIsRotatedBeforeConfirmation() {
        // Arrange
        arrangeVerificationSnapshot();
        User user = pendingUser();
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));
        when(verificationTokenRepository.findByTokenHash(verificationToken.getTokenHash())).thenReturn(
                Optional.empty());

        // Act & Assert
        assertThrows(VerificationTokenValidationException.class, () -> registrationService.verifyEmail(RAW_TOKEN));
        var order = inOrder(userRepository, verificationTokenRepository);
        order.verify(userRepository).findByIdForUpdate(userId);
        order.verify(verificationTokenRepository).findByTokenHash(verificationToken.getTokenHash());
        assertFalse(user.isEmailVerified());
        verifyNoInteractions(rabbitMqOutboxService);
    }

    @Test
    void rollsBackWhenTheWelcomeEmailCannotBeEnqueued() {
        // Arrange
        arrangeVerificationSnapshot();
        when(verificationTokenRepository.findByTokenHash(verificationToken.getTokenHash())).thenReturn(
                Optional.of(verificationToken));
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(pendingUser()));
        doThrow(new IllegalStateException("Outbox write failed")).when(rabbitMqOutboxService)
                .save(eq(userId), eq(WelcomeEmailRequested.EVENT_TYPE), eq(EXCHANGE), eq(ROUTING_KEY), any());

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> registrationService.verifyEmail(RAW_TOKEN));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(transactionStatus);
    }

    private void arrangeVerificationSnapshot() {
        var snapshot = mock(VerificationEmailSnapshot.class);
        when(snapshot.getUserId()).thenReturn(userId);
        when(snapshot.getEncryptedEmail()).thenReturn(ENCRYPTED_EMAIL);
        when(verificationTokenRepository.findUnexpiredEmail(verificationToken.getTokenHash(), now)).thenReturn(
                Optional.of(snapshot));
        when(fieldEncryptionService.decrypt(ENCRYPTED_EMAIL)).thenReturn(EMAIL);
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
    }

    private User pendingUser() {
        return new User(
            userId,
            UUID.randomUUID(),
            ENCRYPTED_FIRST_NAME,
            "encrypted-last-name",
            ENCRYPTED_EMAIL,
            EMAIL_HASH,
            COUNTRY,
            now.minusSeconds(60));
    }

    private void arrangeNewRegistration() {
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(PASSWORD_HASH);
        when(userService.createUser(any())).thenReturn(
                new UserResponse(userId, FIRST_NAME, LAST_NAME, EMAIL, COUNTRY, "PENDING"));
        when(tokenGenerationService.generateToken()).thenReturn(RAW_TOKEN);
        when(fieldEncryptionService.encrypt(FIRST_NAME)).thenReturn(ENCRYPTED_FIRST_NAME);
        when(fieldEncryptionService.encrypt(LAST_NAME)).thenReturn("encrypted-last-name");
        when(fieldEncryptionService.encrypt(EMAIL)).thenReturn(ENCRYPTED_EMAIL);
        when(fieldEncryptionService.encrypt(RAW_TOKEN)).thenReturn(ENCRYPTED_TOKEN);
    }

}
