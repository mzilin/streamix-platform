package com.mariuszilinskas.streamix.auth.identity.config;

import com.mariuszilinskas.streamix.auth.identity.model.OutboxEvent;
import com.mariuszilinskas.streamix.auth.identity.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.messaging.metrics.OutboxMetrics;
import com.mariuszilinskas.streamix.messaging.properties.OutboxRelayProperties;
import com.mariuszilinskas.streamix.messaging.publisher.OutboxPublisher;
import com.mariuszilinskas.streamix.messaging.relay.OutboxRelayTemplate;
import com.mariuszilinskas.streamix.messaging.relay.OutboxRetryPolicy;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class OutboxRelayConfig {

    private final OutboxEventRepository repository;
    private final List<OutboxPublisher> publishers;
    private final OutboxRelayProperties properties;
    private final OutboxRetryPolicy retryPolicy;
    private final TransactionTemplate transactionTemplate;
    private final ObjectProvider<OutboxMetrics> metricsProvider;

    @Bean
    public OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate() {
        return new OutboxRelayTemplate<>(
                repository,
                publishers,
                properties,
                retryPolicy,
                transactionTemplate,
                metricsProvider.getIfAvailable()
        );
    }

    @Bean
    public KafkaAvroSerializer kafkaAvroSerializer(KafkaProperties kafkaProperties) {
        var serializer = new KafkaAvroSerializer();
        serializer.configure(kafkaProperties.buildProducerProperties(), false);
        return serializer;
    }
}
