package com.mariuszilinskas.streamix.accounts.user.relay;

import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.messaging.relay.OutboxRelayTemplate;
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
