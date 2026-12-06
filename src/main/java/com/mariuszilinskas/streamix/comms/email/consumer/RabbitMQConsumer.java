package com.mariuszilinskas.streamix.comms.email.consumer;

import com.mariuszilinskas.streamix.comms.email.dto.EmailRequest;
import com.mariuszilinskas.streamix.comms.email.dto.ResetPasswordRequest;
import com.mariuszilinskas.streamix.comms.email.dto.VerifyEmailRequest;
import com.mariuszilinskas.streamix.comms.email.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/**
 * Listens to the platform emails queue and dispatches incoming messages to the appropriate email handler.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitMQConsumer {

    private final EmailService emailService;

    @RabbitListener(queues = "${rabbitmq.queues.platform-emails}")
    public void consumeEmailMessages(EmailRequest request) {
        switch (request.getType()) {
            case "verify" -> emailService.sendVerifyAccountEmail((VerifyEmailRequest) request);
            case "welcome" -> emailService.sendWelcomeEmail(request);
            case "reset" -> emailService.sendResetPasswordEmail((ResetPasswordRequest) request);
            default -> log.error("Unsupported Email Request type: {}", request.getType());
        }
    }

}
