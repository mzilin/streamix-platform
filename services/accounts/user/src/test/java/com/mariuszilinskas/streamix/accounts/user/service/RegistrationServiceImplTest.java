package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.properties.KafkaProperties;
import com.mariuszilinskas.streamix.accounts.user.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserRegistered;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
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
    private static final String RAW_TOKEN = "verification-token";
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

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        now = Instant.parse("2026-01-01T00:00:00Z");
        request = new RegistrationRequest(" Ada ", " Lovelace ", " ADA@EXAMPLE.COM ", PASSWORD, " GB ");
        var kafkaProperties = new KafkaProperties(new KafkaProperties.Topics(TOPIC, null), null);
        var rabbitMqProperties = new RabbitMqProperties(EXCHANGE, new RabbitMqProperties.RoutingKeys(ROUTING_KEY));
        registrationService = new RegistrationServiceImpl(
            userService,
            kafkaOutboxService,
            new TransactionTemplate(transactionManager),
            Clock.fixed(now, ZoneOffset.UTC),
            fieldEncryptionService,
            deterministicHashService,
            userRepository,
            kafkaProperties,
            passwordEncoder,
            passwordService,
            tokenGenerationService,
            verificationTokenRepository,
            rabbitMqOutboxService,
            rabbitMqProperties);
        when(deterministicHashService.hash(EMAIL)).thenReturn(EMAIL_HASH);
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

    private void arrangeNewRegistration() {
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
