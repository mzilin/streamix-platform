package com.mariuszilinskas.streamix.users.account.relay;

import com.mariuszilinskas.streamix.messaging.relay.OutboxRelayTemplate;
import com.mariuszilinskas.streamix.users.account.model.OutboxEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxRelayScheduler {

    private final OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate;

    @Scheduled(fixedDelayString = "${streamix.outbox.relay.fixed-delay-ms}")
    public void relay() {
        outboxRelayTemplate.relay();
    }
}
