
package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateUserRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.PasswordValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.accounts.user.mapper.UserMapper;
import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.properties.KafkaProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeleted;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeletionRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final FieldEncryptionService encryptionService;
    private final DeterministicHashService deterministicHashService;
    private final UserMapper userMapper;
    private final Clock clock;
    private final VerificationEmailService verificationEmailService;
    private final TransactionTemplate transactions;
    private final KafkaOutboxService<OutboxEvent> outboxService;
    private final KafkaProperties kafkaProperties;

    @Override
    @Transactional
    public UserResponse createUser(InternalRegistrationRequest request) {
        log.info("Creating user [registrationId: '{}']", request.registrationId());

        String emailHash = hashEmail(request.email());

        if (userRepository.existsByEmailHash(emailHash)) {
            log.info("Duplicate email detected [registrationId: '{}']", request.registrationId());
            throw new RegistrationConflictException();
        }

        Instant now = clock.instant();

        User user = new User(
            UUID.randomUUID(),
            request.registrationId(),
            encrypt(request.firstName()),
            encrypt(request.lastName()),
            encrypt(request.email()),
            emailHash,
            request.country(),
            now);

        user = userRepository.saveAndFlush(user);

        return userMapper.toUserResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(UUID userId) {
        log.info("Getting user [userId: '{}']", userId);

        return userMapper.toUserResponse(findUserById(userId));
    }

    @Override
    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request) {
        log.info("Updating user [userId: '{}']", userId);

        User user = findUserById(userId);

        user.updatePersonalDetails(
                encrypt(request.firstName()),
                encrypt(request.lastName()),
                request.country(),
                clock.instant());

        return userMapper.toUserResponse(user);
    }

    @Override
    public UpdateEmailResponse updateUserEmail(UUID userId, UpdateEmailRequest request) {
        log.info("Updating user email [userId: '{}']", userId);

        try {
            passwordService.verifyPassword(new PasswordVerificationRequest(userId, request.password()));
        } catch (CredentialsValidationException ex) {
            throw new PasswordValidationException();
        }

        String emailHash = hashEmail(request.email());
        try {
            return transactions.execute(status -> changeEmail(userId, request.email(), emailHash));
        } catch (DataIntegrityViolationException ex) {
            // Check for a competing claim after the update transaction has rolled back.
            if (userRepository.existsByEmailHash(emailHash)) {
                throw new RegistrationConflictException();
            }
            throw ex;
        }
    }

    private UpdateEmailResponse changeEmail(UUID userId, String email, String emailHash) {
        User user = findUserById(userId);
        if (user.getEmailHash().equals(emailHash)) {
            return userMapper.toUpdateEmailResponse(user);
        }
        if (userRepository.existsByEmailHash(emailHash)) {
            throw new RegistrationConflictException();
        }

        user.changeEmail(encrypt(email), emailHash, clock.instant());
        var response = userMapper.toUpdateEmailResponse(user);
        verificationEmailService.enqueue(userId, user.getEncryptedFirstName(), user.getEncryptedEmail());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDetailsResponse getUserAuthDetailsByEmail(String email) {
        log.info("Getting authentication details by email");

        return userMapper.toAuthDetailsResponse(findUserByEmail(email));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDetailsResponse getUserAuthDetailsByUserId(UUID userId) {
        log.info("Getting authentication details [userId: '{}']", userId);

        return userMapper.toAuthDetailsResponse(findUserById(userId));
    }

    @Override
    public void requestDeletion(UUID userId, AccountDeletionRequest request) {
        log.info("Requesting account deletion [userId: '{}']", userId);

        passwordService.verifyPassword(new PasswordVerificationRequest(userId, request.password()));

        var event = new UserDeletionRequested(UUID.randomUUID(), "1.0", clock.instant(), userId);
        transactions.executeWithoutResult(
                status -> outboxService.save(
                        userId,
                        UserDeletionRequested.class.getSimpleName(),
                        kafkaProperties.topics().userDeletionRequested(),
                        event));
    }

    @Override
    public void deleteUser(UUID userId) {
        log.info("Deleting user and associated data [userId: '{}']", userId);

        transactions.executeWithoutResult(status -> {
            if (!userRepository.existsById(userId)) {
                return;
            }

            var event = new UserDeleted(UUID.randomUUID(), "1.0", clock.instant(), userId);
            outboxService.save(
                    userId,
                    UserDeleted.class.getSimpleName(),
                    kafkaProperties.topics().userDeleted(),
                    event);

            if (userRepository.deleteExistingById(userId) == 0) {
                status.setRollbackOnly();
            }
        });
    }

    private User findUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(User.class, "id", userId));
    }

    private User findUserByEmail(String email) {
        String emailHash = hashEmail(email);

        return userRepository.findByEmailHash(emailHash)
                .orElseThrow(() -> new ResourceNotFoundException(User.class, "email", email));
    }

    private String encrypt(String value) {
        return value == null ? null : encryptionService.encrypt(value);
    }

    private String hashEmail(String email) {
        return deterministicHashService.hash(email.trim().toLowerCase(Locale.ROOT));
    }

}
