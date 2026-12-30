package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.RegistrationResult;
import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.response.InternalRegistrationResponse;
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
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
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
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final Duration VERIFICATION_TOKEN_TTL = Duration.ofHours(24);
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
    private final TokenGenerationService tokenGenerationService;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final RabbitMqProperties rabbitMqProperties;

    @Override
    public RegistrationResponse register(RegistrationRequest request) {
        String emailHash = deterministicHashService.hash(request.email());
        if (userRepository.existsByEmailHash(emailHash)) {
            return RESPONSE;
        }

        String passwordHash = passwordEncoder.encode(request.password());
        var internalRequest = new InternalRegistrationRequest(
            UUID.randomUUID(),
            request.firstName(),
            request.lastName(),
            request.email(),
            request.country());

        try {
            registerUser(internalRequest, emailHash, () -> createNewAccount(internalRequest, passwordHash));
        } catch (RegistrationConflictException ignored) {
            // A concurrent registration won the race. Keep the public response generic.
        }
        return RESPONSE;
    }

    @Override
    public RegistrationResult registerUser(InternalRegistrationRequest request) {
        String emailHash = deterministicHashService.hash(request.email());
        return registerUser(request, emailHash, () -> createNewUser(request));
    }

    @Override
    public void verifyEmail(String rawToken) {
        if (rawToken == null || !VERIFICATION_TOKEN_PATTERN.matcher(rawToken).matches()) {
            throw new VerificationTokenValidationException();
        }

        String tokenHash = TokenHasher.hash(rawToken);
        String encryptedEmail = verificationTokenRepository.findUnexpiredEncryptedEmail(tokenHash, clock.instant())
                .orElseThrow(VerificationTokenValidationException::new);

        // Decrypt before locking the token because the cryptography provider may call KMS.
        String emailHash = deterministicHashService.hash(fieldEncryptionService.decrypt(encryptedEmail));
        transactions.executeWithoutResult(status -> confirmEmail(tokenHash, encryptedEmail, emailHash));
    }

    private void confirmEmail(String tokenHash, String encryptedEmail, String emailHash) {
        VerificationToken token = verificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(VerificationTokenValidationException::new);

        Instant now = clock.instant();
        if (token.isExpired(now) || !encryptedEmail.equals(token.getEncryptedEmail())) {
            throw new VerificationTokenValidationException();
        }

        UUID userId = token.getUserId();
        User user = userRepository.findById(userId).orElseThrow(VerificationTokenValidationException::new);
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

    private RegistrationResult registerUser(
            InternalRegistrationRequest request,
            String emailHash,
            Supplier<RegistrationResult> create
    ) {
        try {
            return transactions.execute(
                    status -> userRepository.findByRegistrationId(request.registrationId())
                            .map(user -> replay(user, emailHash))
                            .orElseGet(create));
        } catch (DataIntegrityViolationException | RegistrationConflictException conflict) {
            // Read the winner only after the losing transaction has rolled back.
            var winner = userRepository.findByRegistrationId(request.registrationId());
            if (winner.isPresent()) {
                return replay(winner.get(), emailHash);
            }
            if (userRepository.existsByEmailHash(emailHash)) {
                throw new RegistrationConflictException();
            }
            throw conflict;
        }
    }

    private RegistrationResult createNewAccount(InternalRegistrationRequest request, String passwordHash) {
        RegistrationResult result = createNewUser(request);
        UUID userId = result.response().userId();
        passwordService.setupPassword(userId, passwordHash);

        String rawToken = tokenGenerationService.generateToken();
        String encryptedFirstName = fieldEncryptionService.encrypt(request.firstName());
        String encryptedEmail = fieldEncryptionService.encrypt(request.email());
        verificationTokenRepository.upsert(
                userId,
                TokenHasher.hash(rawToken),
                encryptedFirstName,
                encryptedEmail,
                clock.instant().plus(VERIFICATION_TOKEN_TTL));

        var verificationEmail = new VerificationEmailRequested(
            userId,
            encryptedFirstName,
            encryptedEmail,
            fieldEncryptionService.encrypt(rawToken));
        rabbitMqOutboxService.save(
                userId,
                VerificationEmailRequested.EVENT_TYPE,
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                verificationEmail);
        return result;
    }

    private RegistrationResult replay(User user, String hash) {
        if (!user.getEmailHash().equals(hash)) {
            throw new RegistrationConflictException();
        }
        return new RegistrationResult(new InternalRegistrationResponse(user.getId()), false);
    }

    private RegistrationResult createNewUser(InternalRegistrationRequest request) {
        UserResponse user = userService.createUser(request);

        var userPayload = new UserRegistered(
            UUID.randomUUID(),
            "1.0",
            clock.instant(),
            user.id(),
            fieldEncryptionService.encrypt(request.email()),
            fieldEncryptionService.encrypt(request.firstName()),
            fieldEncryptionService.encrypt(request.lastName()),
            request.country());
        outboxService.save(
                user.id(),
                UserRegistered.class.getSimpleName(),
                kafkaProperties.topics().userRegistered(),
                userPayload);

        var response = new InternalRegistrationResponse(user.id());
        return new RegistrationResult(response, true);
    }

}
