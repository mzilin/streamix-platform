package com.mariuszilinskas.streamix.accounts.user.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.accounts.user.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class AccountOutboxService extends KafkaOutboxService<OutboxEvent> {

    public AccountOutboxService(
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
