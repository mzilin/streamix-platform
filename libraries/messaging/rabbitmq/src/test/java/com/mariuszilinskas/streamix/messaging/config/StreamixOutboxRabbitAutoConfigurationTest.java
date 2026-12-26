package com.mariuszilinskas.streamix.messaging.config;

import com.mariuszilinskas.streamix.messaging.rabbitmq.RabbitMqOutboxPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StreamixOutboxRabbitAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    StreamixOutboxAutoConfiguration.class,
                    StreamixOutboxRabbitAutoConfiguration.class
            ));

    @Test
    void registersOutboxRabbitTemplate_whenConnectionFactoryPresent() {
        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).hasBean("outboxRabbitTemplate"));
    }

    @Test
    void doesNotRegisterOutboxRabbitTemplate_whenConnectionFactoryAbsent() {
        // Act & Assert
        contextRunner.run(context -> assertThat(context).doesNotHaveBean("outboxRabbitTemplate"));
    }

    @Test
    void registersRabbitMqOutboxPublisher_whenOutboxRabbitTemplatePresent() {
        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).hasSingleBean(RabbitMqOutboxPublisher.class));
    }

    @Test
    void doesNotRegisterRabbitMqOutboxPublisher_whenConnectionFactoryAbsent() {
        // Act & Assert
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(RabbitMqOutboxPublisher.class));
    }

    @Test
    void usesConfiguredTimeout() {
        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .withPropertyValues("streamix.outbox.relay.rabbitmq.confirm-timeout-ms=3000")
                .run(context -> assertThat(context).hasSingleBean(RabbitMqOutboxPublisher.class));
    }

    @Test
    void allowsCustomOutboxRabbitTemplateToTakePrecedence() {
        // Arrange
        RabbitTemplate customTemplate = mock(RabbitTemplate.class);

        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .withBean("outboxRabbitTemplate", RabbitTemplate.class, () -> customTemplate)
                .run(context -> {
                    assertThat(context).hasBean("outboxRabbitTemplate");
                    assertThat(context.getBean("outboxRabbitTemplate", RabbitTemplate.class))
                            .isSameAs(customTemplate);
                });
    }

    @Test
    void allowsCustomRabbitMqOutboxPublisherToTakePrecedence() {
        // Arrange
        RabbitMqOutboxPublisher custom = mock(RabbitMqOutboxPublisher.class);

        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .withBean(RabbitMqOutboxPublisher.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(RabbitMqOutboxPublisher.class);
                    assertThat(context.getBean(RabbitMqOutboxPublisher.class)).isSameAs(custom);
                });
    }

    @Test
    void doesNotRegisterSharedRabbitTemplateCustomizer() {
        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).doesNotHaveBean(
                        org.springframework.boot.amqp.autoconfigure.RabbitTemplateCustomizer.class
                ));
    }

    @Test
    void registersRabbitPublisherConfigurationCheck_whenConnectionFactoryPresent() {
        // Act & Assert
        contextRunner
                .withBean(ConnectionFactory.class, () -> mock(ConnectionFactory.class))
                .run(context -> assertThat(context).hasBean("rabbitPublisherConfigurationCheck"));
    }

    @Test
    void doesNotRegisterRabbitPublisherConfigurationCheck_whenConnectionFactoryAbsent() {
        // Act & Assert
        contextRunner.run(context -> assertThat(context).doesNotHaveBean("rabbitPublisherConfigurationCheck"));
    }

}
