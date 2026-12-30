package com.mariuszilinskas.streamix.accounts.user;

import com.mariuszilinskas.streamix.accounts.user.client.TokenGrpcClient;
import com.mariuszilinskas.streamix.accounts.user.config.GrpcConfig;
import com.mariuszilinskas.streamix.accounts.user.config.OutboxRelayConfig;
import com.mariuszilinskas.streamix.accounts.user.consumer.KafkaConsumer;
import com.mariuszilinskas.streamix.accounts.user.controller.AddressController;
import com.mariuszilinskas.streamix.accounts.user.controller.RegistrationController;
import com.mariuszilinskas.streamix.accounts.user.controller.UserController;
import com.mariuszilinskas.streamix.accounts.user.controller.admin.UserAdminController;
import com.mariuszilinskas.streamix.accounts.user.grpc.UserGrpcService;
import com.mariuszilinskas.streamix.accounts.user.repository.AddressRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.PasswordRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.accounts.user.repository.VerificationTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.service.AccountOutboxService;
import com.mariuszilinskas.streamix.accounts.user.service.AddressService;
import com.mariuszilinskas.streamix.accounts.user.service.RegistrationService;
import com.mariuszilinskas.streamix.accounts.user.service.TokenGenerationService;
import com.mariuszilinskas.streamix.accounts.user.service.UserRabbitMqOutboxService;
import com.mariuszilinskas.streamix.accounts.user.service.UserService;
import com.mariuszilinskas.streamix.accounts.user.service.admin.UserAdminService;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.messaging.rabbitmq.RabbitMqOutboxPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

import static com.mariuszilinskas.streamix.catalog.StreamixService.ACCOUNTS_SESSION;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertSame;

@SpringBootTest
class AccountServiceApplicationTests {

    private final ApplicationContext context;

    @Autowired
    AccountServiceApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresAccountServices() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AddressService.class),
                () -> context.getBean(PasswordEncoder.class),
                () -> context.getBean(RegistrationService.class),
                () -> context.getBean(TokenGenerationService.class),
                () -> context.getBean(UserAdminService.class),
                () -> context.getBean(UserService.class));
    }

    @Test
    void wiresAccountRepositories() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AddressRepository.class),
                () -> context.getBean(OutboxEventRepository.class),
                () -> context.getBean(PasswordRepository.class),
                () -> context.getBean(ResetTokenRepository.class),
                () -> context.getBean(UserRepository.class),
                () -> context.getBean(VerificationTokenRepository.class));
    }

    @Test
    void wiresAccountTransports() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AddressController.class),
                () -> context.getBean(UserAdminController.class),
                () -> context.getBean(UserController.class),
                () -> context.getBean(RegistrationController.class),
                () -> context.getBean(UserGrpcService.class),
                () -> context.getBean(TokenGrpcClient.class),
                () -> context.getBean(AccountOutboxService.class),
                () -> context.getBean(UserRabbitMqOutboxService.class),
                () -> context.getBean(RabbitMqOutboxPublisher.class),
                () -> context.getBean(KafkaConsumer.class));
    }

    @Test
    void wiresSessionStubWithTheSharedChannel() {
        // Arrange
        var channels = context.getBean(StreamixGrpcChannelFactory.class);
        var tokens = context.getBean(TokenServiceGrpc.TokenServiceBlockingStub.class);

        // Act & Assert
        assertSame(channels.get(ACCOUNTS_SESSION), tokens.getChannel());
    }

    @Test
    void wiresAccountTransportConfiguration() {
        // Act & Assert
        assertAll(() -> context.getBean(GrpcConfig.class), () -> context.getBean(OutboxRelayConfig.class));
    }

}
