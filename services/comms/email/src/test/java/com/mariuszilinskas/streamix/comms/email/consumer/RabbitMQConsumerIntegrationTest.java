package com.mariuszilinskas.streamix.comms.email.consumer;

import com.mariuszilinskas.streamix.comms.email.service.EmailService;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.amqp.rabbit.listener.api.ChannelAwareMessageListener;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
class RabbitMQConsumerIntegrationTest {

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private MessageConverter converter;

    private ChannelAwareMessageListener listener;
    private JsonMapper json;
    private VerificationEmailRequested verification;
    private WelcomeEmailRequested welcome;
    private PasswordResetEmailRequested reset;

    @BeforeEach
    void setUp(@Autowired RabbitListenerEndpointRegistry registry) {
        var container = registry.getListenerContainers().iterator().next();
        listener = assertInstanceOf(ChannelAwareMessageListener.class, container.getMessageListener());
        json = new JsonMapper();
        UUID userId = UUID.randomUUID();
        String firstName = "encrypted-first-name";
        String email = "encrypted-email";
        verification = new VerificationEmailRequested(userId, firstName, email, "encrypted-verification-token");
        welcome = new WelcomeEmailRequested(userId, firstName, email);
        reset = new PasswordResetEmailRequested(userId, firstName, email, "encrypted-reset-token");
    }

    @Test
    void dispatchesEachEventIdToItsEmailHandler() throws Exception {
        // Act
        listener.onMessage(message("email.verification.requested", verification), null);
        listener.onMessage(message("email.welcome.requested", welcome), null);
        listener.onMessage(message("email.password-reset.requested", reset), null);

        // Assert
        verify(emailService).sendVerifyAccountEmail(verification);
        verify(emailService).sendWelcomeEmail(welcome);
        verify(emailService).sendResetPasswordEmail(reset);
        verifyNoMoreInteractions(emailService);
    }

    @Test
    void rejectsMissingUnknownAndClassNameTypeHeaders() {
        // Arrange
        Message missing = message(null, welcome);
        Message unknown = message("email.unknown.requested", welcome);
        Message className = message(WelcomeEmailRequested.class.getName(), welcome);

        // Act & Assert
        assertThrows(MessageConversionException.class, () -> converter.fromMessage(missing));
        assertThrows(MessageConversionException.class, () -> converter.fromMessage(unknown));
        assertThrows(MessageConversionException.class, () -> converter.fromMessage(className));
    }

    private Message message(String eventType, Object payload) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        if (eventType != null) {
            properties.setHeader("__TypeId__", eventType);
        }
        return new Message(json.writeValueAsBytes(payload), properties);
    }

}
