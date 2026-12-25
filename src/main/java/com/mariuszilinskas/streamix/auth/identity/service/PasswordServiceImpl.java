package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.UserGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.*;
import com.mariuszilinskas.streamix.auth.identity.exception.*;
import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.model.Password;
import com.mariuszilinskas.streamix.auth.identity.model.UserStatus;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.auth.identity.properties.RabbitMqProperties;
import com.mariuszilinskas.streamix.auth.identity.repository.PasswordRepository;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordServiceImpl implements PasswordService {

    private final UserService userService;
    private final PasswordRepository passwordRepository;
    private final ResetTokenService resetTokenService;
    private final RabbitMqOutboxService<OutboxEvent> rabbitMqOutboxService;
    private final RabbitMqProperties rabbitMqProperties;
    private final MaskingService maskingService;
    private final PasswordEncoder passwordEncoder;
    private final FieldEncryptionService fieldEncryptionService;
    private final UserGrpcClient userGrpcClient;
    private final Clock clock;

    @Override
    @Transactional
    public void setupPassword(UUID userId, String passwordHash) {
        Password password = new Password(userId, clock.instant());
        password.updatePasswordHash(passwordHash, clock.instant());

        try {
            passwordRepository.saveAndFlush(password);
        } catch (DataIntegrityViolationException exception) {
            throw new EntityExistsException(Password.class, "userId", userId);
        }

        log.info("Password successfully created for User [userId: '{}']", userId);
    }

    @Override
    @Transactional(noRollbackFor = CredentialsValidationException.class)
    public void verifyPassword(PasswordVerificationRequest request) {
        log.info("Verifying Password for User [userId: '{}']", request.userId());
        Password password = getPasswordByUserIdForUpdate(request.userId());
        validatePassword(request.password(), password);
        updateHashedPassword(password, request.password());
    }

    @Override
    @Transactional
    public void requestPasswordRecovery(PasswordRecoveryRequest request) {
        log.info("Setting Password Reset Token for User [email: '{}']",
                maskingService.maskEmail(request.email()));

        AuthDetails authDetails = userService.getUserAuthDetailsWithEmail(request.email());
        UserStatus status = authDetails.status();
        if (UserStatus.blocksCredentialAccess(status)) {
            throw new UserStatusAccessException(status.name());
        }

        UserResponse response = getUserInfo(authDetails.userId());
        String token = resetTokenService.createResetToken(authDetails.userId());

        var emailRequest = new PasswordResetEmailRequested(
                authDetails.userId(),
                fieldEncryptionService.encrypt(response.firstName()),
                fieldEncryptionService.encrypt(response.email()),
                fieldEncryptionService.encrypt(token)
        );

        rabbitMqOutboxService.save(
                authDetails.userId(),
                PasswordResetEmailRequested.class.getSimpleName(),
                rabbitMqProperties.exchange(),
                rabbitMqProperties.routingKeys().platformEmails(),
                emailRequest
        );
    }

    private UserResponse getUserInfo(UUID userId) {
        return userGrpcClient.getUser(userId);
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
    @Transactional(noRollbackFor = CredentialsValidationException.class)
    public void updatePassword(UUID userId, PasswordUpdateRequest request) {
        log.info("Updating Password for User [userId: '{}']", userId);

        Password password = passwordRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException(Password.class, "userId", userId));

        validatePassword(request.currentPassword(), password);
        updateHashedPassword(password, request.newPassword());
    }

    private Password getPasswordByUserIdForUpdate(UUID userId) {
        return passwordRepository.findByUserIdForUpdate(userId)
                .orElseThrow(CredentialsValidationException::new);
    }

    private void validatePassword(String providedPassword, Password storedPassword) {
        Instant now = clock.instant();

        if (storedPassword.isLocked(now)) {
            throw new CredentialsValidationException();
        }

        if (!passwordEncoder.matches(providedPassword, storedPassword.getPasswordHash())) {
            storedPassword.recordFailedAttempt(now);

            if (storedPassword.hasExceededAttempts(IdentityUtils.MAX_FAILED_ATTEMPTS)) {
                storedPassword.lockUntil(now.plus(IdentityUtils.LOCKOUT_DURATION), now);
            }

            throw new CredentialsValidationException();
        }

        storedPassword.resetFailedAttempts(now);
    }

    private void updateHashedPassword(Password password, String newPassword) {
        password.updatePasswordHash(passwordEncoder.encode(newPassword), clock.instant());
    }

    @Override
    @Transactional
    public void disablePassword(UUID userId) {
        // TODO: finish
    }

    @Override
    @Transactional
    public void deleteUserPasswords(UUID userId) {
        log.info("Deleting Passwords for User [userId: '{}']", userId);
        passwordRepository.deleteByUserId(userId);
    }

}
