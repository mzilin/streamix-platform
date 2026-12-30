package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordRecoveryRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordResetRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordUpdateRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.accounts.user.model.Password;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.model.UserStatus;
import com.mariuszilinskas.streamix.accounts.user.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.PasswordRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.masking.service.MaskingService;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordServiceImpl implements PasswordService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private final PasswordRepository passwordRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final UserRepository userRepository;
    private final ResetTokenService resetTokenService;
    private final TokenGenerationService tokenGenerationService;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final RabbitMqProperties rabbitMqProperties;
    private final MaskingService maskingService;
    private final DeterministicHashService deterministicHashService;
    private final FieldEncryptionService fieldEncryptionService;

    @Override
    @Transactional
    public void setupPassword(UUID userId, String passwordHash) {
        Instant now = clock.instant();
        Password password = new Password(userId, now);
        password.updatePasswordHash(passwordHash, now);

        try {
            passwordRepository.saveAndFlush(password);
        } catch (DataIntegrityViolationException exception) {
            throw new EntityExistsException(Password.class, "userId", userId);
        }

        log.info("Password created for user [userId: '{}']", userId);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = CredentialsValidationException.class)
    public void verifyPassword(PasswordVerificationRequest request) {
        log.info("Verifying password for user [userId: '{}']", request.userId());
        Password password = passwordRepository.findByUserIdForUpdate(request.userId())
                .orElseThrow(CredentialsValidationException::new);

        validatePassword(request.password(), password);
        updateHashedPassword(password, request.password());
    }

    @Override
    @Transactional
    public void requestPasswordRecovery(PasswordRecoveryRequest request) {
        log.info("Requesting password recovery [email: '{}']", maskingService.maskEmail(request.email()));

        String emailHash = deterministicHashService.hash(request.email());
        User user = userRepository.findByEmailHash(emailHash).orElseThrow(CredentialsValidationException::new);
        UserStatus status = user.getStatus();
        if (UserStatus.blocksCredentialAccess(status)) {
            throw new UserStatusAccessException(status.name());
        }

        UUID userId = user.getId();
        String rawToken = tokenGenerationService.generateToken();
        var emailRequest = new PasswordResetEmailRequested(
            userId,
            user.getEncryptedFirstName(),
            user.getEncryptedEmail(),
            fieldEncryptionService.encrypt(rawToken));

        resetTokenService.rotateResetToken(userId, rawToken);
        rabbitMqOutboxService.save(
                userId,
                PasswordResetEmailRequested.EVENT_TYPE,
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                emailRequest);
    }

    @Override
    @Transactional
    public void resetPassword(PasswordResetRequest request) {
        UUID userId = resetTokenService.consumeResetToken(request.resetToken());
        Password password = passwordRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> new Password(userId, clock.instant()));
        updateHashedPassword(password, request.password());
        passwordRepository.save(password);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = CredentialsValidationException.class)
    public void updatePassword(UUID userId, PasswordUpdateRequest request) {
        log.info("Updating password for user [userId: '{}']", userId);

        Password password = passwordRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException(Password.class, "userId", userId));

        validatePassword(request.currentPassword(), password);
        updateHashedPassword(password, request.newPassword());
    }

    private void validatePassword(String providedPassword, Password storedPassword) {
        Instant now = clock.instant();
        if (storedPassword.isLocked(now)) {
            throw new CredentialsValidationException();
        }

        if (!passwordEncoder.matches(providedPassword, storedPassword.getPasswordHash())) {
            storedPassword.recordFailedAttempt(now);
            if (storedPassword.hasExceededAttempts(MAX_FAILED_ATTEMPTS)) {
                storedPassword.lockUntil(now.plus(LOCKOUT_DURATION), now);
            }
            throw new CredentialsValidationException();
        }
    }

    private void updateHashedPassword(Password password, String newPassword) {
        password.updatePasswordHash(passwordEncoder.encode(newPassword), clock.instant());
    }

    @Override
    @Transactional
    public void disablePassword(UUID userId) {
        // TODO: finish and check if we need route in controller for this
    }

    @Override
    @Transactional
    public void deleteUserPasswords(UUID userId) {
        log.info("Deleting Passwords for User [userId: '{}']", userId);
        passwordRepository.deleteByUserId(userId);
    }

}
