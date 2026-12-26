package com.mariuszilinskas.streamix.auth.identity.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events", schema = "streamix_identity")
public class OutboxEvent extends AbstractOutboxEvent {

    protected OutboxEvent() {
    }

    public OutboxEvent(
            UUID aggregateId,
            String eventType,
            String topic,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    ) {
        super(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
    }

    public OutboxEvent(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            JsonNode payloadJson,
            Instant createdAt
    ) {
        super(aggregateId, eventType, exchangeName, routingKey, payloadJson, createdAt);
    }

}
