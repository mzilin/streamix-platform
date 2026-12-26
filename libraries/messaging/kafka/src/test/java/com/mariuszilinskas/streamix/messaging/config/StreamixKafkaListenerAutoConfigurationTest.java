package com.mariuszilinskas.streamix.messaging.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StreamixKafkaListenerAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(StreamixKafkaListenerAutoConfiguration.class))
            .withPropertyValues("streamix.messaging.kafka.listener.enabled=true");

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void registersDltKafkaTemplate_whenKafkaTemplatePresent() {
        // Arrange
        KafkaTemplate<Object, Object> mockKafkaTemplate = mock(KafkaTemplate.class);
        ProducerFactory<Object, Object> mockProducerFactory = mock(ProducerFactory.class);
        ProducerFactory<Object, byte[]> mockDltFactory = mock(ProducerFactory.class);
        when(mockKafkaTemplate.getProducerFactory()).thenReturn(mockProducerFactory);
        when(mockProducerFactory.copyWithConfigurationOverride(any())).thenReturn((ProducerFactory) mockDltFactory);

        // Act & Assert
        contextRunner
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mockKafkaTemplate)
                .run(context -> assertThat(context).hasBean("dltKafkaTemplate"));
    }

    @Test
    void doesNotRegisterDltKafkaTemplate_whenKafkaTemplateAbsent() {
        // Act & Assert
        contextRunner.run(context -> assertThat(context).doesNotHaveBean("dltKafkaTemplate"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void allowsCustomDltKafkaTemplateToTakePrecedence() {
        // Arrange
        KafkaTemplate<?, byte[]> custom = mock(KafkaTemplate.class);

        // Act & Assert
        contextRunner
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean("dltKafkaTemplate", KafkaTemplate.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasBean("dltKafkaTemplate");
                    assertThat(context.getBean("dltKafkaTemplate", KafkaTemplate.class)).isSameAs(custom);
                });
    }

    @Test
    @SuppressWarnings("unchecked")
    void registersErrorHandler_whenKafkaTemplatesPresent() {
        // Act & Assert
        contextRunner
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean("dltKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .run(context -> assertThat(context).hasSingleBean(DefaultErrorHandler.class));
    }

    @Test
    void doesNotRegisterErrorHandler_whenKafkaTemplatesAbsent() {
        // Act & Assert
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(DefaultErrorHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void registersListenerContainerFactory_whenConsumerFactoryAndErrorHandlerPresent() {
        // Act & Assert
        contextRunner
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean("dltKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean(ConsumerFactory.class, () -> mock(ConsumerFactory.class))
                .run(context -> assertThat(context).hasSingleBean(ConcurrentKafkaListenerContainerFactory.class));
    }

    @Test
    void doesNotRegisterListenerContainerFactory_whenConsumerFactoryAbsent() {
        // Act & Assert
        contextRunner.run(context ->
                assertThat(context).doesNotHaveBean(ConcurrentKafkaListenerContainerFactory.class)
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void allowsCustomErrorHandlerToTakePrecedence() {
        // Arrange
        DefaultErrorHandler custom = mock(DefaultErrorHandler.class);

        // Act & Assert
        contextRunner
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean("dltKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean(DefaultErrorHandler.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(DefaultErrorHandler.class);
                    assertThat(context.getBean(DefaultErrorHandler.class)).isSameAs(custom);
                });
    }

    @Test
    @SuppressWarnings("unchecked")
    void allowsCustomListenerContainerFactoryToTakePrecedence() {
        // Arrange
        ConcurrentKafkaListenerContainerFactory<?, ?> custom = mock(ConcurrentKafkaListenerContainerFactory.class);

        // Act & Assert
        contextRunner
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean("dltKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean(ConsumerFactory.class, () -> mock(ConsumerFactory.class))
                .withBean(ConcurrentKafkaListenerContainerFactory.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(ConcurrentKafkaListenerContainerFactory.class);
                    assertThat(context.getBean(ConcurrentKafkaListenerContainerFactory.class)).isSameAs(custom);
                });
    }

    @Test
    @SuppressWarnings("unchecked")
    void skipsAllBeans_whenListenerDisabledViaProperty() {
        // Act & Assert
        contextRunner
                .withPropertyValues("streamix.messaging.kafka.listener.enabled=false")
                .withBean("kafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean("dltKafkaTemplate", KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean(ConsumerFactory.class, () -> mock(ConsumerFactory.class))
                .run(context -> {
                    assertThat(context).doesNotHaveBean(DefaultErrorHandler.class);
                    assertThat(context).doesNotHaveBean(ConcurrentKafkaListenerContainerFactory.class);
                });
    }

}
