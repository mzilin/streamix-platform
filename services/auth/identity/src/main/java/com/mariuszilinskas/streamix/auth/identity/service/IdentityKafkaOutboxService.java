package com.mariuszilinskas.streamix.auth.identity.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class IdentityKafkaOutboxService extends KafkaOutboxService<OutboxEvent> {

    public IdentityKafkaOutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper,
            KafkaAvroSerializer kafkaAvroSerializer,
            Clock clock
    ) {
        super(repository, objectMapper, kafkaAvroSerializer, clock);
    }

    @Override
    protected OutboxEvent createKafkaEvent(
            UUID aggregateId,
            String eventType,
            String topic,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    ) {
        return new OutboxEvent(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
    }

}
