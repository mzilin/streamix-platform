package com.mariuszilinskas.streamix.auth.identity.producer;

import com.mariuszilinskas.streamix.auth.identity.dto.ResetPasswordEmailRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.VerificationEmailRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.WelcomeEmailRequest;
import com.mariuszilinskas.streamix.auth.identity.properties.RabbitMqProperties;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RabbitMqProducer {

    private static final Logger logger = LoggerFactory.getLogger(RabbitMqProducer.class);
    private final RabbitTemplate rabbitTemplate;
    private final RabbitMqProperties props;

    public void sendVerificationEmailMessage(VerificationEmailRequest request) {
        logger.info("Sending Verification Email message: {}", request);
        rabbitTemplate.convertAndSend(props.exchange(), props.routingKeys().platformEmails(), request);
    }

    public void sendWelcomeEmailMessage(WelcomeEmailRequest request) {
        logger.info("Sending Welcome Email message: {}", request);
        rabbitTemplate.convertAndSend(props.exchange(), props.routingKeys().platformEmails(), request);
    }

    public void sendResetPasswordEmailMessage(ResetPasswordEmailRequest request) {
        logger.info("Sending Reset Password Email message: {}", request);
        rabbitTemplate.convertAndSend(props.exchange(), props.routingKeys().platformEmails(), request);
    }

}
