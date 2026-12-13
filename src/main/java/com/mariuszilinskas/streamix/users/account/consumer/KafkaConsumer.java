package com.mariuszilinskas.streamix.users.account.consumer;

import com.mariuszilinskas.streamix.contracts.kafka.user.UserEmailVerified;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeletionRequested;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Kafka event consumer that handles identity and user lifecycle events from upstream services.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumer {

    private final UserService userService;

    @KafkaListener(
            topics = "${kafka.topics.identity-verified}",
            groupId = "${kafka.groups.identity-verification}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleIdentityVerified(UserEmailVerified event) {
        log.info("Received UserEmailVerified event [userId: '{}']", event.getUserId());
        userService.verifyUser(event.getUserId());
    }

    @KafkaListener(
            topics = "${kafka.topics.user-deletion-requested}",
            groupId = "${kafka.groups.user-deletion}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleUserDeletionRequested(UserDeletionRequested event) {
        log.info("Received UserDeletionRequested event [userId: '{}']", event.getUserId());
        userService.deleteUser(event.getUserId());
    }

}
