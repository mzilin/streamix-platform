package com.mariuszilinskas.streamix.auth.identity.consumer;

import com.mariuszilinskas.streamix.UserDeletedEvent;
import com.mariuszilinskas.streamix.auth.identity.service.DataDeletionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Listens for Kafka events that require identity data to be cleaned up.
 */
@Service
@RequiredArgsConstructor
public class KafkaConsumer {

    private static final Logger logger = LoggerFactory.getLogger(KafkaConsumer.class);

    private final DataDeletionService dataDeletionService;

    @KafkaListener(
            topics = "${kafka.topics.user-deleted}",
            groupId = "${kafka.groups.user-deletion}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleUserDeleted(UserDeletedEvent event) {
        logger.info("Received UserDeletedEvent event [userId: '{}']", event.getUserId());
        dataDeletionService.deleteUserAuthData(event.getUserId());
    }

}
