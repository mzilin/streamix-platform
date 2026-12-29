package com.mariuszilinskas.streamix.accounts.user.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.accounts.user.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserRabbitMqOutboxServiceTest {

    @Mock
    private OutboxEventRepository repository;

    private UserRabbitMqOutboxService outbox;
    private ObjectMapper objectMapper;
    private Instant now;
    private UUID userId;
    private String encryptedFirstName;
    private String encryptedEmail;

    @BeforeEach
    void setUp() {
        now = Instant.parse("2026-01-01T00:00:00Z");
        userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        encryptedFirstName = "encrypted-first-name";
        encryptedEmail = "encrypted-email";
        objectMapper = new ObjectMapper();
        outbox = new UserRabbitMqOutboxService(repository, objectMapper, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void savesVerificationEmailRequest() {
        // Arrange
        var request = new VerificationEmailRequested(
                userId,
                encryptedFirstName,
                encryptedEmail,
                "encrypted-verification-token"
        );

        // Act
        outbox.save(userId, VerificationEmailRequested.EVENT_TYPE, "streamix", "platform-emails.routing-key", request);

        // Assert
        assertSavedEmail("email.verification.requested", request);
    }

    @Test
    void savesWelcomeEmailRequest() {
        // Arrange
        var request = new WelcomeEmailRequested(userId, encryptedFirstName, encryptedEmail);

        // Act
        outbox.save(userId, WelcomeEmailRequested.EVENT_TYPE, "streamix", "platform-emails.routing-key", request);

        // Assert
        assertSavedEmail("email.welcome.requested", request);
    }

    @Test
    void savesPasswordResetEmailRequest() {
        // Arrange
        var request = new PasswordResetEmailRequested(
                userId,
                encryptedFirstName,
                encryptedEmail,
                "encrypted-reset-token"
        );

        // Act
        outbox.save(userId, PasswordResetEmailRequested.EVENT_TYPE, "streamix", "platform-emails.routing-key", request);

        // Assert
        assertSavedEmail("email.password-reset.requested", request);
    }

    private void assertSavedEmail(String eventType, Object request) {
        var captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(captor.capture());
        OutboxEvent event = captor.getValue();
        JsonNode expectedPayload = objectMapper.valueToTree(request);
        assertEquals(userId, event.getAggregateId());
        assertEquals(OutboxDestination.RABBITMQ, event.getDestination());
        assertEquals(eventType, event.getEventType());
        assertEquals("streamix", event.getExchangeName());
        assertEquals("platform-emails.routing-key", event.getRoutingKey());
        assertEquals(expectedPayload, event.getPayloadJson());
        assertEquals(now, event.getCreatedAt());
    }

}
