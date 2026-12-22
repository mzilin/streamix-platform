package com.mariuszilinskas.streamix.auth.identity;

import com.mariuszilinskas.streamix.auth.identity.client.RegistrationServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.client.TokenServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.client.UserServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.consumer.KafkaConsumer;
import com.mariuszilinskas.streamix.auth.identity.controller.AccountController;
import com.mariuszilinskas.streamix.auth.identity.controller.AuthController;
import com.mariuszilinskas.streamix.auth.identity.controller.PasswordController;
import com.mariuszilinskas.streamix.auth.identity.repository.PasswordRepository;
import com.mariuszilinskas.streamix.auth.identity.repository.RegistrationRepository;
import com.mariuszilinskas.streamix.auth.identity.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.service.AccountService;
import com.mariuszilinskas.streamix.auth.identity.service.AuthService;
import com.mariuszilinskas.streamix.auth.identity.service.DataDeletionService;
import com.mariuszilinskas.streamix.auth.identity.service.IdentityRabbitMqOutboxService;
import com.mariuszilinskas.streamix.auth.identity.service.JwtService;
import com.mariuszilinskas.streamix.auth.identity.service.PasswordService;
import com.mariuszilinskas.streamix.auth.identity.service.PasswordServiceGrpcService;
import com.mariuszilinskas.streamix.auth.identity.service.RegistrationSetupService;
import com.mariuszilinskas.streamix.auth.identity.service.ResetTokenService;
import com.mariuszilinskas.streamix.auth.identity.service.TokenGenerationService;
import com.mariuszilinskas.streamix.auth.identity.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest
class IdentityServiceApplicationTests {

    private final ApplicationContext context;

    @Autowired
    IdentityServiceApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresIdentityServices() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AccountService.class),
                () -> context.getBean(AuthService.class),
                () -> context.getBean(DataDeletionService.class),
                () -> context.getBean(JwtService.class),
                () -> context.getBean(PasswordService.class),
                () -> context.getBean(PasswordEncoder.class),
                () -> context.getBean(RegistrationSetupService.class),
                () -> context.getBean(ResetTokenService.class),
                () -> context.getBean(TokenGenerationService.class),
                () -> context.getBean(UserService.class)
        );
    }

    @Test
    void wiresIdentityRepositories() {
        // Act & Assert
        assertAll(
                () -> context.getBean(PasswordRepository.class),
                () -> context.getBean(RegistrationRepository.class),
                () -> context.getBean(ResetTokenRepository.class),
                () -> context.getBean(VerificationTokenRepository.class)
        );
    }

    @Test
    void wiresIdentityTransports() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AccountController.class),
                () -> context.getBean(AuthController.class),
                () -> context.getBean(PasswordController.class),
                () -> context.getBean(PasswordServiceGrpcService.class),
                () -> context.getBean(RegistrationServiceGrpcClient.class),
                () -> context.getBean(TokenServiceGrpcClient.class),
                () -> context.getBean(UserServiceGrpcClient.class),
                () -> context.getBean(IdentityRabbitMqOutboxService.class),
                () -> context.getBean(KafkaConsumer.class)
        );
    }

}
