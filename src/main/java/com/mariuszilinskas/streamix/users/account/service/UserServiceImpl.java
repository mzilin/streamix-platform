
package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.client.IdentityFeignClient;
import com.mariuszilinskas.streamix.users.account.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.users.account.dto.DeleteUserRequest;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailRequest;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.users.account.dto.UpdateUserRequest;
import com.mariuszilinskas.streamix.users.account.dto.UserResponse;
import com.mariuszilinskas.streamix.users.account.dto.VerifyPasswordRequest;
import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.users.account.exception.PasswordValidationException;
import com.mariuszilinskas.streamix.users.account.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.users.account.mapper.UserMapper;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.producer.RabbitMQProducer;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final IdentityFeignClient identityFeignClient;
    private final RabbitMQProducer rabbitMQProducer;
    private final FieldEncryptionService encryptionService;
    private final DeterministicHashService deterministicHashService;
    private final UserMapper userMapper;
    private final Clock clock;

    @Override
    @Transactional
    public UserResponse createUser(InternalRegistrationRequest request) {
        logger.info("Creating user [registrationId: '{}']", request.registrationId());

        String emailHash = hashEmail(request.email());

        if (userRepository.existsByEmailHash(emailHash)) {
            logger.info("Duplicate email detected [registrationId: '{}']", request.registrationId());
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
                now
        );

        user = userRepository.save(user);

        return userMapper.toUserResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUser(UUID userId) {
        logger.info("Getting user [userId: '{}']", userId);

        return userMapper.toUserResponse(findUserById(userId));
    }

    @Override
    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request) {
        logger.info("Updating user [userId: '{}']", userId);

        User user = findUserById(userId);

        user.updatePersonalDetails(
                encrypt(request.firstName()),
                encrypt(request.lastName()),
                request.country(),
                clock.instant()
        );

        return userMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public UpdateEmailResponse updateUserEmail(UUID userId, UpdateEmailRequest request) {
        logger.info("Updating user email [userId: '{}']", userId);

        User user = findUserById(userId);

        verifyPassword(new VerifyPasswordRequest(userId, request.password()));

        String emailHash = hashEmail(request.email());

        if (!user.getEmailHash().equals(emailHash) && userRepository.existsByEmailHash(emailHash)) {
            throw new RegistrationConflictException();
        }

        user.changeEmail(encrypt(request.email()), emailHash, clock.instant());

        rabbitMQProducer.sendResetPasscodeMessage(userId);

        return userMapper.toUpdateEmailResponse(user);
    }

    @Override
    @Transactional
    public void verifyUser(UUID userId) {
        logger.info("Verifying user [userId: '{}']", userId);

        User user = findUserById(userId);
        user.verifyEmail(clock.instant());
    }

    @Override
    @Transactional
    public void activateUser(UUID userId) {
        logger.info("Activating user [userId: '{}']", userId);

        User user = findUserById(userId);
        user.activateUser(clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDetailsResponse getUserAuthDetailsByEmail(String email) {
        logger.info("Getting authentication details by email");

        return userMapper.toAuthDetailsResponse(findUserByEmail(email));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDetailsResponse getUserAuthDetailsByUserId(UUID userId) {
        logger.info("Getting authentication details [userId: '{}']", userId);

        return userMapper.toAuthDetailsResponse(findUserById(userId));
    }

    @Override
    @Transactional
    public void deleteUser(UUID userId, DeleteUserRequest request) {
        logger.info("Deleting user and associated data [userId: '{}']", userId);

        verifyPassword(new VerifyPasswordRequest(userId, request.password()));

        userRepository.deleteById(userId);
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

    private void verifyPassword(VerifyPasswordRequest request) {
        try {
            // TODO: Add API key authentication.
            identityFeignClient.verifyPassword(request);
        } catch (FeignException ex) {
            logger.warn("Password verification failed [status: '{}']", ex.status());
            throw new PasswordValidationException();
        }
    }

    private String encrypt(String value) {
        return value == null ? null : encryptionService.encrypt(value);
    }

    private String hashEmail(String email) {
        return deterministicHashService.hash(email.trim().toLowerCase(Locale.ROOT));
    }

}
