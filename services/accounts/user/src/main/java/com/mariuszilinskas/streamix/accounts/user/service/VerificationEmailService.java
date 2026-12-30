package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.accounts.user.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VerificationEmailService {

    private static final Duration VERIFICATION_TOKEN_TTL = Duration.ofHours(24);

    private final TokenGenerationService tokenGenerationService;
    private final FieldEncryptionService fieldEncryptionService;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final RabbitMqProperties rabbitMqProperties;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(UUID userId, String encryptedFirstName, String encryptedEmail) {
        String rawToken = tokenGenerationService.generateToken();
        var email = new VerificationEmailRequested(
            userId,
            encryptedFirstName,
            encryptedEmail,
            fieldEncryptionService.encrypt(rawToken));

        verificationTokenRepository.upsert(
                userId,
                TokenHasher.hash(rawToken),
                encryptedFirstName,
                encryptedEmail,
                clock.instant().plus(VERIFICATION_TOKEN_TTL));
        rabbitMqOutboxService.save(
                userId,
                VerificationEmailRequested.EVENT_TYPE,
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                email);
    }

}
