package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.model.Registration;
import com.mariuszilinskas.streamix.auth.identity.model.RegistrationState;
import com.mariuszilinskas.streamix.auth.identity.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.auth.identity.repository.RegistrationRepository;
import com.mariuszilinskas.streamix.auth.identity.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.util.TokenHasher;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Clock;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationSetupService {

    private final Clock clock;
    private final RegistrationRepository registrationRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final PasswordService passwordService;
    private final TokenGenerationService tokenGenerationService;
    private final FieldEncryptionService fieldEncryptionService;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final RabbitMqProperties rabbitMqProperties;

    private static final Duration VERIFICATION_TOKEN_TTL = Duration.ofHours(24);

    @Transactional
    public void setupAndQueue(UUID operationId) {
        Registration operation = registrationRepository
                .lockById(operationId)
                .orElseThrow(() -> new ResourceNotFoundException(Registration.class, "operationId", operationId));

        if (operation.getState() == RegistrationState.VERIFICATION_PENDING
                || operation.getState() == RegistrationState.VERIFIED) {
            return;
        }
        if (operation.getState() != RegistrationState.ACCOUNT_CREATED) {
            throw new IllegalStateException("Registration operation is not ready for credential setup");
        }

        UUID userId = operation.getUserId();
        passwordService.setupPassword(userId, operation.getPasswordHash());

        String rawToken = tokenGenerationService.generateToken();
        String tokenHash = TokenHasher.hash(rawToken);
        var now = clock.instant();
        verificationTokenRepository.upsert(
                userId,
                tokenHash,
                operation.getEncryptedFirstName(),
                operation.getEncryptedEmail(),
                now.plus(VERIFICATION_TOKEN_TTL)
        );

        var emailPayload = new VerificationEmailRequested(
                userId,
                operation.getEncryptedFirstName(),
                operation.getEncryptedEmail(),
                fieldEncryptionService.encrypt(rawToken)
        );
        rabbitMqOutboxService.save(
                userId,
                VerificationEmailRequested.class.getSimpleName(),
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                emailPayload
        );

        operation.markVerificationPending(now);
        registrationRepository.save(operation);

        log.info("Credential setup completed for User [userId: '{}']", userId);
    }
}
