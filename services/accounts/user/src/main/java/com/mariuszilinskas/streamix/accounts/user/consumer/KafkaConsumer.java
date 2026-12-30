package com.mariuszilinskas.streamix.accounts.user.consumer;

import com.mariuszilinskas.streamix.accounts.user.service.UserService;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeletionRequested;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Kafka event consumer for user deletion requests.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumer {

    private final UserService userService;

    @KafkaListener(
        topics = "${kafka.topics.user-deletion-requested}",
        groupId = "${kafka.groups.user-deletion}",
        containerFactory = "kafkaListenerContainerFactory")
    public void handleUserDeletionRequested(UserDeletionRequested event) {
        log.info("Received UserDeletionRequested event [userId: '{}']", event.getUserId());
        userService.deleteUser(event.getUserId());
    }

}
