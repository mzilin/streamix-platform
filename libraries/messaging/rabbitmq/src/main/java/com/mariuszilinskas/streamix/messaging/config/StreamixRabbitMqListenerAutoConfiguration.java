package com.mariuszilinskas.streamix.messaging.config;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.ClassMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass({RabbitTemplate.class, JacksonJsonMessageConverter.class})
@ConditionalOnProperty(prefix = "streamix.messaging.rabbitmq.listener", name = "enabled", havingValue = "true")
public class StreamixRabbitMqListenerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(MessageConverter.class)
    public MessageConverter rabbitMessageConverter(ObjectProvider<ClassMapper> classMapperProvider) {
        var converter = new JacksonJsonMessageConverter();
        classMapperProvider.ifAvailable(converter::setClassMapper);
        return converter;
    }

}
