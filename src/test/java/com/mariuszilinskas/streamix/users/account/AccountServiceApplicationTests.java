package com.mariuszilinskas.streamix.users.account;

import com.mariuszilinskas.streamix.users.account.client.IdentityServiceGrpcClient;
import com.mariuszilinskas.streamix.users.account.config.GrpcConfig;
import com.mariuszilinskas.streamix.users.account.config.OutboxRelayConfig;
import com.mariuszilinskas.streamix.users.account.consumer.KafkaConsumer;
import com.mariuszilinskas.streamix.users.account.controller.AddressController;
import com.mariuszilinskas.streamix.users.account.controller.UserController;
import com.mariuszilinskas.streamix.users.account.controller.admin.UserAdminController;
import com.mariuszilinskas.streamix.users.account.repository.AddressRepository;
import com.mariuszilinskas.streamix.users.account.repository.OutboxEventRepository;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.users.account.service.AccountOutboxService;
import com.mariuszilinskas.streamix.users.account.service.AddressService;
import com.mariuszilinskas.streamix.users.account.service.RegistrationService;
import com.mariuszilinskas.streamix.users.account.service.RegistrationServiceGrpcService;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import com.mariuszilinskas.streamix.users.account.service.UserServiceGrpcService;
import com.mariuszilinskas.streamix.users.account.service.admin.UserAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertAll;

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
                () -> context.getBean(RegistrationServiceGrpcService.class),
                () -> context.getBean(UserServiceGrpcService.class),
                () -> context.getBean(IdentityServiceGrpcClient.class),
                () -> context.getBean(AccountOutboxService.class),
                () -> context.getBean(KafkaConsumer.class)
        );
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
