package com.mariuszilinskas.streamix.auth.identity.consumer;

import com.mariuszilinskas.streamix.events.UserDeletedEvent;
import com.mariuszilinskas.streamix.auth.identity.service.DataDeletionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Listens for Kafka events that require identity data to be cleaned up.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumer {

    private final DataDeletionService dataDeletionService;

    @KafkaListener(
            topics = "${kafka.topics.user-deleted}",
            groupId = "${kafka.groups.user-deletion}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleUserDeleted(UserDeletedEvent event) {
        log.info("Received UserDeletedEvent event [userId: '{}']", event.getUserId());
        dataDeletionService.deleteUserAuthData(event.getUserId());
    }

}
