package com.mariuszilinskas.streamix.users.account;

import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.users.account.client.PasswordGrpcClient;
import com.mariuszilinskas.streamix.users.account.config.GrpcConfig;
import com.mariuszilinskas.streamix.users.account.config.OutboxRelayConfig;
import com.mariuszilinskas.streamix.users.account.consumer.KafkaConsumer;
import com.mariuszilinskas.streamix.users.account.controller.AddressController;
import com.mariuszilinskas.streamix.users.account.controller.UserController;
import com.mariuszilinskas.streamix.users.account.controller.admin.UserAdminController;
import com.mariuszilinskas.streamix.users.account.grpc.RegistrationGrpcService;
import com.mariuszilinskas.streamix.users.account.grpc.UserGrpcService;
import com.mariuszilinskas.streamix.users.account.repository.AddressRepository;
import com.mariuszilinskas.streamix.users.account.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.users.account.service.AccountOutboxService;
import com.mariuszilinskas.streamix.users.account.service.AddressService;
import com.mariuszilinskas.streamix.users.account.service.RegistrationService;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import com.mariuszilinskas.streamix.users.account.service.admin.UserAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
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
                () -> context.getBean(RegistrationService.class),
                () -> context.getBean(UserAdminService.class),
                () -> context.getBean(UserService.class)
        );
    }

    @Test
    void wiresAccountRepositories() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AddressRepository.class),
                () -> context.getBean(OutboxEventRepository.class),
                () -> context.getBean(UserRepository.class)
        );
    }

    @Test
    void wiresAccountTransports() {
        // Act & Assert
        assertAll(
                () -> context.getBean(AddressController.class),
                () -> context.getBean(UserAdminController.class),
                () -> context.getBean(UserController.class),
                () -> context.getBean(RegistrationGrpcService.class),
                () -> context.getBean(UserGrpcService.class),
                () -> context.getBean(PasswordGrpcClient.class),
                () -> context.getBean(AccountOutboxService.class),
                () -> context.getBean(KafkaConsumer.class)
        );
    }

    @Test
    void wiresIdentityStubWithTheSharedChannel() {
        // Arrange
        var channels = context.getBean(StreamixGrpcChannelFactory.class);
        var passwords = context.getBean(PasswordServiceGrpc.PasswordServiceBlockingStub.class);

        // Act & Assert
        assertSame(channels.get(AUTH_IDENTITY), passwords.getChannel());
    }

    @Test
    void wiresAccountTransportConfiguration() {
        // Act & Assert
        assertAll(
                () -> context.getBean(GrpcConfig.class),
                () -> context.getBean(OutboxRelayConfig.class)
        );
    }

}
