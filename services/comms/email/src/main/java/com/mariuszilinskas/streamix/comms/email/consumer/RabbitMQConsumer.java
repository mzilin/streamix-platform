package com.mariuszilinskas.streamix.comms.email.consumer;

import com.mariuszilinskas.streamix.comms.email.service.EmailService;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.PasswordResetEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.VerificationEmailRequested;
import com.mariuszilinskas.streamix.contracts.rabbitmq.email.WelcomeEmailRequested;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/**
 * Listens to the platform emails queue and dispatches incoming messages to the appropriate email handler.
 */
@Slf4j
@Service
@RabbitListener(queues = "${rabbitmq.queues.platform-emails}")
@RequiredArgsConstructor
public class RabbitMQConsumer {

    private final EmailService emailService;

    @RabbitHandler
    public void consumeEmail(VerificationEmailRequested request) {
        emailService.sendVerifyAccountEmail(request);
    }

    @RabbitHandler
    public void consumeEmail(WelcomeEmailRequested request) {
        emailService.sendWelcomeEmail(request);
    }

    @RabbitHandler
    public void consumeEmail(PasswordResetEmailRequested request) {
        emailService.sendResetPasswordEmail(request);
    }

}
