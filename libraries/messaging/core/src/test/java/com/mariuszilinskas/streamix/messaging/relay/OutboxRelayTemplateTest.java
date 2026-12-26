package com.mariuszilinskas.streamix.messaging.relay;

import com.mariuszilinskas.streamix.messaging.fixtures.TestOutboxEvent;
import com.mariuszilinskas.streamix.messaging.metrics.OutboxMetrics;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.properties.OutboxRelayProperties;
import com.mariuszilinskas.streamix.messaging.publisher.OutboxPublisher;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTemplateTest {

    @Mock
    private OutboxEventRepositoryBase<TestOutboxEvent> repository;
    @Mock
    private OutboxPublisher kafkaPublisher;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private OutboxMetrics metrics;

    private static final Instant FIXED_NOW = Instant.parse("2025-01-01T12:00:00Z");
    private OutboxRelayProperties properties;
    private OutboxRelayTemplate<TestOutboxEvent> relay;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        properties = new OutboxRelayProperties(10, 5, 5_000L, 160_000L, 30_000L);
        OutboxRetryPolicy retryPolicy = new OutboxRetryPolicy(
                properties.baseBackoffMs(),
                properties.maxBackoffMs(),
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                () -> 1.0
        );

        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

        relay = new OutboxRelayTemplate<>(
                repository,
                List.of(kafkaPublisher),
                properties,
                retryPolicy,
                transactionTemplate,
                null
        );
        lenient().when(kafkaPublisher.supports(OutboxDestination.KAFKA)).thenReturn(true);
    }

    private TestOutboxEvent pendingKafkaEvent() {
        TestOutboxEvent event = mock(TestOutboxEvent.class);
        lenient().when(event.getId()).thenReturn(UUID.randomUUID());
        lenient().when(event.getEventType()).thenReturn("TestEvent");
        lenient().when(event.getDestination()).thenReturn(OutboxDestination.KAFKA);
        lenient().when(event.getAttempts()).thenReturn(0);
        return event;
    }

    @Test
    void relay_successfulPublication_marksEventPublished() throws Exception {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doNothing().when(kafkaPublisher).publish(event);

        // Act
        relay.relay();

        // Assert
        verify(repository).markPublished(eq(event.getId()), eq(FIXED_NOW), any(UUID.class));
        verify(repository, never()).scheduleRetry(any(), anyInt(), any(), any(), any(UUID.class));
        verify(repository, never()).markFailed(any(), any(), any(), anyInt(), any(UUID.class));
    }

    @Test
    void relay_publisherThrows_schedulesRetry() throws Exception {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doThrow(new RuntimeException("broker down")).when(kafkaPublisher).publish(event);

        // Act
        relay.relay();

        // Assert
        verify(repository).scheduleRetry(eq(event.getId()), eq(1), any(Instant.class), anyString(), any(UUID.class));
        verify(repository, never()).markPublished(any(), any(), any(UUID.class));
    }

    @Test
    void relay_exhaustedMaxAttempts_marksEventFailed() throws Exception {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(event.getAttempts()).thenReturn(properties.maxAttempts() - 1);
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doThrow(new RuntimeException("still failing")).when(kafkaPublisher).publish(event);

        // Act
        relay.relay();

        // Assert
        verify(repository).markFailed(
                eq(event.getId()),
                eq(FIXED_NOW),
                anyString(),
                eq(properties.maxAttempts()),
                any(UUID.class)
        );
        verify(repository, never()).scheduleRetry(any(), anyInt(), any(), any(), any(UUID.class));
    }

    @Test
    void relay_oneFailureDoesNotBlockOtherEvents() throws Exception {
        // Arrange
        TestOutboxEvent failing = pendingKafkaEvent();
        TestOutboxEvent succeeding = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(
                List.of(failing, succeeding)
        );
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doThrow(new RuntimeException("oops")).when(kafkaPublisher).publish(failing);
        doNothing().when(kafkaPublisher).publish(succeeding);

        // Act
        relay.relay();

        // Assert
        verify(repository).scheduleRetry(eq(failing.getId()), anyInt(), any(), any(), any(UUID.class));
        verify(repository).markPublished(eq(succeeding.getId()), any(), any(UUID.class));
    }

    @Test
    void relay_noEligibleEvents_doesNothing() throws Exception {
        // Arrange
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of());

        // Act
        relay.relay();

        // Assert
        verify(repository, never()).claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class));
        verify(kafkaPublisher, never()).publish(any());
    }

    @Test
    void relay_noPublisherForDestination_schedulesRetry() {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(event.getDestination()).thenReturn(OutboxDestination.RABBITMQ);
        when(kafkaPublisher.supports(OutboxDestination.RABBITMQ)).thenReturn(false);
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);

        // Act
        relay.relay();

        // Assert
        verify(repository).scheduleRetry(eq(event.getId()), anyInt(), any(), anyString(), any(UUID.class));
        verify(repository, never()).markPublished(any(), any(), any(UUID.class));
    }

    @Test
    void relay_eventNotMarkedPublishedBeforeBrokerConfirmation() throws Exception {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);

        doAnswer(invocation -> {
            verify(repository, never()).markPublished(any(), any(), any(UUID.class));
            return null;
        }).when(kafkaPublisher).publish(event);

        // Act & Assert
        assertThatCode(() -> relay.relay()).doesNotThrowAnyException();
    }

    @Test
    void relay_retryScheduledWithExponentialBackoff() throws Exception {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doThrow(new RuntimeException("fail")).when(kafkaPublisher).publish(event);

        // Act
        relay.relay();

        // Assert
        // attempt 1: delay = 5000ms base, so nextAttemptAt = FIXED_NOW + 5s
        Instant expectedNext = FIXED_NOW.plusMillis(5_000L);
        verify(repository).scheduleRetry(eq(event.getId()), eq(1), eq(expectedNext), anyString(), any(UUID.class));
    }

    @Test
    void relay_eachEventClaimedWithUniqueToken() {
        // Arrange
        TestOutboxEvent event1 = pendingKafkaEvent();
        TestOutboxEvent event2 = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event1, event2));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);

        // Act
        relay.relay();

        // Assert
        // claimEvent called once per event, each with a UUID token
        verify(repository, times(2)).claimEvent(any(UUID.class), anyString(), any(), any(), any(UUID.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void relay_staleToken_doesNotRecordMetrics() throws Exception {
        // Arrange
        OutboxMetrics localMetrics = mock(OutboxMetrics.class);
        OutboxRelayTemplate<TestOutboxEvent> relayWithLocalMetrics = relayWith(localMetrics);

        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doNothing().when(kafkaPublisher).publish(event);
        when(repository.markPublished(any(), any(), any(UUID.class))).thenReturn(0); // stale token

        // Act
        relayWithLocalMetrics.relay();

        // Assert
        verify(localMetrics, never()).recordPublished(any());
    }

    @Test
    void relay_unclaimedEvent_isNotProcessed() throws Exception {
        // Arrange
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(0);

        // Act
        relay.relay();

        // Assert
        verify(kafkaPublisher, never()).publish(any());
        verify(repository, never()).markPublished(any(), any(), any(UUID.class));
    }

    @Test
    void relay_successfulPublication_recordsPublishedMetric() throws Exception {
        // Arrange
        OutboxRelayTemplate<TestOutboxEvent> relayWithMetrics = relayWith(metrics);
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doNothing().when(kafkaPublisher).publish(event);
        when(repository.markPublished(any(), any(), any(UUID.class))).thenReturn(1);

        // Act
        relayWithMetrics.relay();

        // Assert
        verify(metrics).recordPublished(OutboxDestination.KAFKA);
    }

    @Test
    void relay_publisherThrows_recordsRetriedMetric() throws Exception {
        // Arrange
        OutboxRelayTemplate<TestOutboxEvent> relayWithMetrics = relayWith(metrics);
        TestOutboxEvent event = pendingKafkaEvent();
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doThrow(new RuntimeException("broker down")).when(kafkaPublisher).publish(event);
        when(repository.scheduleRetry(any(), anyInt(), any(), any(), any(UUID.class))).thenReturn(1);

        // Act
        relayWithMetrics.relay();

        // Assert
        verify(metrics).recordRetried(OutboxDestination.KAFKA);
    }

    @Test
    void relay_exhaustedMaxAttempts_recordsFailedMetric() throws Exception {
        // Arrange
        OutboxRelayTemplate<TestOutboxEvent> relayWithMetrics = relayWith(metrics);
        TestOutboxEvent event = pendingKafkaEvent();
        when(event.getAttempts()).thenReturn(properties.maxAttempts() - 1);
        when(repository.findEligibleForClaim(any(), any(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claimEvent(any(UUID.class), any(), any(), any(), any(UUID.class))).thenReturn(1);
        doThrow(new RuntimeException("still failing")).when(kafkaPublisher).publish(event);
        when(repository.markFailed(any(), any(), any(), anyInt(), any(UUID.class))).thenReturn(1);

        // Act
        relayWithMetrics.relay();

        // Assert
        verify(metrics).recordFailed(OutboxDestination.KAFKA);
    }

    private OutboxRelayTemplate<TestOutboxEvent> relayWith(OutboxMetrics outboxMetrics) {
        OutboxRetryPolicy retryPolicy = new OutboxRetryPolicy(
                properties.baseBackoffMs(),
                properties.maxBackoffMs(),
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                () -> 1.0
        );
        return new OutboxRelayTemplate<>(
                repository,
                List.of(kafkaPublisher),
                properties,
                retryPolicy,
                transactionTemplate,
                outboxMetrics
        );
    }

}
