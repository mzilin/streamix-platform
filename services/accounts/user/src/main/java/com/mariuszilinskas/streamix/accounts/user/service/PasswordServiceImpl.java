package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.model.Password;
import com.mariuszilinskas.streamix.accounts.user.repository.PasswordRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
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
        String passwordHash = passwordEncoder.encode(request.password());
        password.updatePasswordHash(passwordHash, clock.instant());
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

}
