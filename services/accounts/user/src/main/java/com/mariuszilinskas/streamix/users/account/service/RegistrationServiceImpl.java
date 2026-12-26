package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.contracts.kafka.user.UserRegistered;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import com.mariuszilinskas.streamix.users.account.dto.RegistrationResult;
import com.mariuszilinskas.streamix.users.account.dto.UserResponse;
import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.users.account.dto.response.InternalRegistrationResponse;
import com.mariuszilinskas.streamix.users.account.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.users.account.model.OutboxEvent;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.properties.KafkaProperties;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private final UserService userService;
    private final KafkaOutboxService<OutboxEvent> outboxService;
    private final TransactionTemplate transactions;
    private final Clock clock;
    private final FieldEncryptionService fieldEncryptionService;
    private final DeterministicHashService deterministicHashService;
    private final UserRepository userRepository;
    private final KafkaProperties kafkaProperties;

    @Override
    public RegistrationResult registerUser(InternalRegistrationRequest request) {
        String hash = deterministicHashService.hash(request.email());
        try {
            return transactions.execute(
                    status -> userRepository.findByRegistrationId(request.registrationId()).map(
                            user -> replay(user, hash)
                    ).orElseGet(() -> createNewUser(request))
            );
        } catch (DataIntegrityViolationException | RegistrationConflictException conflict) {
            // Read the winner only after the losing transaction has rolled back.
            var winner = userRepository.findByRegistrationId(request.registrationId());
            if (winner.isPresent()) {
                return replay(winner.get(), hash);
            }
            if (userRepository.existsByEmailHash(hash)) {
                throw new RegistrationConflictException();
            }
            throw conflict;
        }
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
                request.country()
        );
        outboxService.save(
                user.id(),
                UserRegistered.class.getSimpleName(),
                kafkaProperties.topics().userRegistered(),
                userPayload
        );

        var response = new InternalRegistrationResponse(user.id());
        return new RegistrationResult(response, true);
    }

}
