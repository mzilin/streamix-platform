package com.mariuszilinskas.streamix.users.account.consumer;

import com.mariuszilinskas.streamix.IdentityVerifiedEvent;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KafkaConsumer {

    private static final Logger logger = LoggerFactory.getLogger(KafkaConsumer.class);
    private final UserService userService;

    @KafkaListener(
            topics = "${kafka.topics.identity-verified}",
            groupId = "${kafka.groups.identity-verification}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleIdentityVerified(IdentityVerifiedEvent event) {
        logger.info("Received IdentityVerified event [userId: '{}']", event.getUserId());
        userService.verifyUser(event.getUserId());
    }

}
