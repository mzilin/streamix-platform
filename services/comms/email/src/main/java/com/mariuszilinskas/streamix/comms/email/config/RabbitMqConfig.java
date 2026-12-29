package com.mariuszilinskas.streamix.comms.email.config;

import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import com.mariuszilinskas.streamix.messaging.rabbitmq.RabbitMqClassMapper;
import org.springframework.amqp.support.converter.ClassMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class RabbitMqConfig {

    @Bean
    ClassMapper emailClassMapper() {
        return new RabbitMqClassMapper(
                Map.of(
                        VerificationEmailRequested.EVENT_TYPE,
                        VerificationEmailRequested.class,
                        WelcomeEmailRequested.EVENT_TYPE,
                        WelcomeEmailRequested.class,
                        PasswordResetEmailRequested.EVENT_TYPE,
                        PasswordResetEmailRequested.class));
    }

}
