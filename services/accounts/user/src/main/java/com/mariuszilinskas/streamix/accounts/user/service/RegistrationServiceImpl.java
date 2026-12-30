package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.request.CreateUserRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.accounts.user.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.accounts.user.exception.VerificationTokenValidationException;
import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.model.VerificationToken;
import com.mariuszilinskas.streamix.accounts.user.properties.KafkaProperties;
import com.mariuszilinskas.streamix.accounts.user.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserRegistered;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final Pattern VERIFICATION_TOKEN_PATTERN = Pattern.compile("[0-9a-f]{64}");
    private static final RegistrationResponse RESPONSE = new RegistrationResponse(
        "Registration initiated. Check your email.");

    private final UserService userService;
    private final KafkaOutboxService<OutboxEvent> outboxService;
    private final TransactionTemplate transactions;
    private final Clock clock;
    private final FieldEncryptionService fieldEncryptionService;
    private final DeterministicHashService deterministicHashService;
    private final UserRepository userRepository;
    private final KafkaProperties kafkaProperties;
    private final PasswordEncoder passwordEncoder;
    private final PasswordService passwordService;
    private final VerificationEmailService verificationEmailService;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final RabbitMqProperties rabbitMqProperties;

    @Override
    public RegistrationResponse registerUser(RegistrationRequest request) {
        String emailHash = deterministicHashService.hash(request.email());
        if (userRepository.existsByEmailHash(emailHash)) {
            return RESPONSE;
        }

        String passwordHash = passwordEncoder.encode(request.password());
        try {
            transactions.executeWithoutResult(status -> createNewAccount(request, passwordHash));
        } catch (RegistrationConflictException ignored) {
            // A concurrent registration won the race. Keep the public response generic.
        } catch (DataIntegrityViolationException conflict) {
            if (!userRepository.existsByEmailHash(emailHash)) {
                throw conflict;
            }
        }
        return RESPONSE;
    }

    @Override
    public void verifyEmail(String rawToken) {
        if (rawToken == null || !VERIFICATION_TOKEN_PATTERN.matcher(rawToken).matches()) {
            throw new VerificationTokenValidationException();
        }

        String tokenHash = TokenHasher.hash(rawToken);
        var snapshot = verificationTokenRepository.findUnexpiredEmail(tokenHash, clock.instant())
                .orElseThrow(VerificationTokenValidationException::new);
        UUID userId = snapshot.getUserId();
        String encryptedEmail = snapshot.getEncryptedEmail();

        // Decrypt before locking the token because the cryptography provider may call KMS.
        String emailHash = deterministicHashService.hash(fieldEncryptionService.decrypt(encryptedEmail));
        transactions.executeWithoutResult(status -> confirmEmail(userId, tokenHash, encryptedEmail, emailHash));
    }

    private void confirmEmail(UUID userId, String tokenHash, String encryptedEmail, String emailHash) {
        // Email changes flush the user before rotating the token. Use the same lock order here.
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(VerificationTokenValidationException::new);
        VerificationToken token = verificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(VerificationTokenValidationException::new);

        Instant now = clock.instant();
        if (token.isExpired(now) || !userId.equals(token.getUserId()) || !encryptedEmail.equals(
                token.getEncryptedEmail())) {
            throw new VerificationTokenValidationException();
        }

        if (user.isEmailVerified() || !emailHash.equals(user.getEmailHash())) {
            throw new VerificationTokenValidationException();
        }

        user.verifyEmail(now);
        verificationTokenRepository.delete(token);

        var welcomeEmail = new WelcomeEmailRequested(userId, token.getEncryptedFirstName(), token.getEncryptedEmail());
        rabbitMqOutboxService.save(
                userId,
                WelcomeEmailRequested.EVENT_TYPE,
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                welcomeEmail);
    }

    private void createNewAccount(RegistrationRequest request, String passwordHash) {
        var createUserRequest = new CreateUserRequest(
            request.firstName(),
            request.lastName(),
            request.email(),
            request.country());
        UUID userId = userService.createUser(createUserRequest);
        String encryptedFirstName = fieldEncryptionService.encrypt(request.firstName());
        String encryptedEmail = fieldEncryptionService.encrypt(request.email());
        var userPayload = new UserRegistered(
            UUID.randomUUID(),
            "1.0",
            clock.instant(),
            userId,
            encryptedEmail,
            encryptedFirstName,
            fieldEncryptionService.encrypt(request.lastName()),
            request.country());
        outboxService.save(
                userId,
                UserRegistered.class.getSimpleName(),
                kafkaProperties.topics().userRegistered(),
                userPayload);

        passwordService.setupPassword(userId, passwordHash);
        verificationEmailService.enqueue(userId, encryptedFirstName, encryptedEmail);
    }

}
