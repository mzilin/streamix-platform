package com.mariuszilinskas.streamix.users.account.relay;

import com.mariuszilinskas.streamix.users.account.model.OutboxEvent;
import com.mariuszilinskas.streamix.messaging.relay.OutboxRelayTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxRelayScheduler {

    private final OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate;

    @Scheduled(fixedDelayString = "${outbox.relay.fixed-delay-ms:5000}")
    public void relay() {
        outboxRelayTemplate.relay();
    }
}
