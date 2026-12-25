package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.util.TokenHasher;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserEmailVerified;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeletionRequested;
import com.mariuszilinskas.streamix.auth.identity.client.RegistrationGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.exception.DuplicateRegistrationException;
import com.mariuszilinskas.streamix.auth.identity.exception.VerificationTokenValidationException;
import com.mariuszilinskas.streamix.auth.identity.model.Registration;
import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import com.mariuszilinskas.streamix.auth.identity.model.RegistrationState;
import com.mariuszilinskas.streamix.auth.identity.model.VerificationToken;
import com.mariuszilinskas.streamix.auth.identity.properties.KafkaProperties;
import com.mariuszilinskas.streamix.auth.identity.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.auth.identity.repository.RegistrationRepository;
import com.mariuszilinskas.streamix.auth.identity.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Duplicate registration attempts in blocking states silently return the generic response
 * to prevent email enumeration.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final RegistrationRepository registrationRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RegistrationGrpcClient registrationGrpcClient;
    private final KafkaOutboxService<OutboxEvent> kafkaOutboxService;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final FieldEncryptionService fieldEncryptionService;
    private final DeterministicHashService deterministicHashService;
    private final RegistrationSetupService registrationSetupService;
    private final PasswordService passwordService;
    private final KafkaProperties kafkaProperties;
    private final RabbitMqProperties rabbitMqProperties;
    private final MaskingService maskingService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final TransactionTemplate transactions;

    private static final String GENERIC_RESPONSE = "Registration initiated. Check your email.";

    private static final List<RegistrationState> UNCONFIRMED_STATES = List.of(
            RegistrationState.INITIATED, RegistrationState.FAILED_REQUIRES_RECONCILIATION
    );

    @Override
    public RegistrationResponse register(RegistrationRequest request) {
        log.info("Processing registration for email [{}]", maskingService.maskEmail(request.email()));
        String emailHash = deterministicHashService.hash(request.email().toLowerCase(Locale.ROOT));
        Registration registration = selectRegistration(request, emailHash);
        if (registration.getState() == RegistrationState.ACCOUNT_CREATED
                || (UNCONFIRMED_STATES.contains(registration.getState())
                        && createAccount(registration))) {
            registrationSetupService.setupAndQueue(registration.getId());
        }
        return new RegistrationResponse(GENERIC_RESPONSE);
    }

    private Registration selectRegistration(RegistrationRequest request, String emailHash) {
        var existing = transactions.execute(status -> findRegistration(emailHash));
        if (existing != null) {
            return existing;
        }

        // Keep encryption and password hashing outside the per-email database lock.
        var candidate = prepareRegistration(request, emailHash);
        return transactions.execute(status -> {
            registrationRepository.lockEmailRegistration(emailHash);
            var winner = findRegistration(emailHash);
            return winner != null ? winner : registrationRepository.save(candidate);
        });
    }

    private Registration findRegistration(String emailHash) {
        return registrationRepository.findResumableOrBlocking(emailHash, PageRequest.of(0, 1))
                .stream().findFirst().orElse(null);
    }

    private Registration prepareRegistration(RegistrationRequest request, String emailHash) {
        Instant now = clock.instant();
        return new Registration(
                UUID.randomUUID(),
                fieldEncryptionService.encrypt(request.firstName()),
                fieldEncryptionService.encrypt(request.lastName()),
                fieldEncryptionService.encrypt(request.email()),
                emailHash,
                request.country(),
                passwordEncoder.encode(request.password()),
                now.plus(IdentityUtils.OPERATION_TTL),
                now
        );
    }

    private boolean createAccount(Registration registration) {
        var request = new AccountRegistrationRequest(
                registration.getRegistrationId(),
                fieldEncryptionService.decrypt(registration.getEncryptedFirstName()),
                fieldEncryptionService.decrypt(registration.getEncryptedLastName()),
                fieldEncryptionService.decrypt(registration.getEncryptedEmail()),
                registration.getCountry()
        );
        UUID id = registration.getId();
        AccountRegistrationResponse response;
        try {
            response = registrationGrpcClient.registerUser(request);
        } catch (DuplicateRegistrationException ex) {
            transactions.executeWithoutResult(status -> {
                var current = registrationRepository.lockById(id).orElseThrow();
                if (UNCONFIRMED_STATES.contains(current.getState())) {
                    current.markDuplicateIgnored(clock.instant());
                }
            });
            return false;
        } catch (RuntimeException ex) {
            transactions.executeWithoutResult(status -> {
                var current = registrationRepository.lockById(id).orElseThrow();
                if (current.getState() == RegistrationState.INITIATED) {
                    current.markFailed(clock.instant());
                }
            });
            throw ex;
        }

        transactions.executeWithoutResult(status -> {
            var current = registrationRepository.lockById(id).orElseThrow();
            if (UNCONFIRMED_STATES.contains(current.getState())) {
                current.markAccountCreated(response.userId(), clock.instant());
            }
        });
        return true;
    }

    @Override
    @Transactional
    public void verifyEmail(String rawToken) {
        if (rawToken == null || !rawToken.matches("[0-9a-f]{64}")) {
            throw new VerificationTokenValidationException();
        }

        String tokenHash = TokenHasher.hash(rawToken);

        VerificationToken token = verificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(VerificationTokenValidationException::new);

        Instant now = clock.instant();

        if (token.isExpired(now)) {
            throw new VerificationTokenValidationException();
        }

        UUID userId = token.getUserId();
        String firstName = fieldEncryptionService.decrypt(token.getEncryptedFirstName());
        String email = fieldEncryptionService.decrypt(token.getEncryptedEmail());

        log.info("Verifying email for User [userId: '{}']", userId);

        Registration registration = registrationRepository.findByUserId(userId)
                .orElseThrow(VerificationTokenValidationException::new);

        registration.markVerified(now);
        registrationRepository.save(registration);

        // Consume token
        verificationTokenRepository.delete(token);

        // Kafka event
        var userEmailVerifiedEvent = new UserEmailVerified(
                UUID.randomUUID(),
                "1.0",
                now,
                userId,
                email
        );

        kafkaOutboxService.save(
                userId,
                UserEmailVerified.class.getSimpleName(),
                kafkaProperties.topics().userEmailVerified(),
                userEmailVerifiedEvent
        );

        // Welcome email.
        var welcomeRequest = new WelcomeEmailRequested(
                userId,
                fieldEncryptionService.encrypt(firstName),
                fieldEncryptionService.encrypt(email)
        );

        rabbitMqOutboxService.save(
                userId,
                WelcomeEmailRequested.class.getSimpleName(),
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                welcomeRequest
        );
    }

    @Override
    @Transactional
    public void requestDeletion(UUID userId, AccountDeletionRequest request) {
        log.info("Processing account deletion request [userId: '{}']", userId);

        var passwordVerificationRequest = new PasswordVerificationRequest(userId, request.password());
        passwordService.verifyPassword(passwordVerificationRequest);

        Instant now = clock.instant();

        UserDeletionRequested event = new UserDeletionRequested(
                UUID.randomUUID(),
                "1.0",
                now,
                userId
        );

        kafkaOutboxService.save(
                userId,
                UserDeletionRequested.class.getSimpleName(),
                kafkaProperties.topics().userDeletionRequested(),
                event
        );

        log.info("Account deletion requested successfully [userId: '{}']", userId);
    }

}
