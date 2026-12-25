package com.mariuszilinskas.streamix.auth.identity.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.messaging.service.RabbitMqOutboxService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class IdentityRabbitMqOutboxService extends RabbitMqOutboxService<OutboxEvent> {

    public IdentityRabbitMqOutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        super(repository, objectMapper, clock);
    }

    @Override
    protected OutboxEvent createRabbitMqEvent(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            JsonNode payload,
            Instant createdAt
    ) {
        return new OutboxEvent(aggregateId, eventType, exchangeName, routingKey, payload, createdAt);
    }

}
