package com.mariuszilinskas.streamix.comms.email;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.mariuszilinskas.streamix.comms.email.config.AwsSesConfig;
import com.mariuszilinskas.streamix.comms.email.consumer.RabbitMQConsumer;
import com.mariuszilinskas.streamix.comms.email.repository.EmailLogRepository;
import com.mariuszilinskas.streamix.comms.email.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest
class EmailServiceApplicationTests {

    private final ApplicationContext context;

    @Autowired
    EmailServiceApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresEmailService() {
        // Act & Assert
        context.getBean(EmailService.class);
    }

    @Test
    void wiresEmailRepository() {
        // Act & Assert
        context.getBean(EmailLogRepository.class);
    }

    @Test
    void wiresEmailTransports() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AwsSesConfig.class),
                () -> context.getBean(AmazonSimpleEmailService.class),
                () -> context.getBean(RabbitMQConsumer.class)
        );
    }

}
