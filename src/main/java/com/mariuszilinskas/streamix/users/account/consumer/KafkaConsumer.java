package com.mariuszilinskas.streamix.users.account.consumer;

import com.mariuszilinskas.streamix.events.IdentityVerifiedEvent;
import com.mariuszilinskas.streamix.events.UserDeletionRequestedEvent;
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
    public void handleIdentityVerified(IdentityVerifiedEvent event) {
        log.info("Received IdentityVerified event [userId: '{}']", event.getUserId());
        userService.verifyUser(event.getUserId());
    }

    @KafkaListener(
            topics = "${kafka.topics.user-deletion-requested}",
            groupId = "${kafka.groups.user-deletion}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleUserDeletionRequested(UserDeletionRequestedEvent event) {
        log.info("Received UserDeletionRequestedEvent event [userId: '{}']", event.getUserId());
        userService.deleteUser(event.getUserId());
    }

}
