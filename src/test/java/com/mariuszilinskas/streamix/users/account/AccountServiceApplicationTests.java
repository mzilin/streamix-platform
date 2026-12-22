package com.mariuszilinskas.streamix.users.account;

import com.mariuszilinskas.streamix.users.account.client.IdentityServiceGrpcClient;
import com.mariuszilinskas.streamix.users.account.config.GrpcConfig;
import com.mariuszilinskas.streamix.users.account.config.OutboxRelayConfig;
import com.mariuszilinskas.streamix.users.account.consumer.KafkaConsumer;
import com.mariuszilinskas.streamix.users.account.controller.admin.UserAdminController;
import com.mariuszilinskas.streamix.users.account.controller.UserController;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.users.account.service.AccountOutboxService;
import com.mariuszilinskas.streamix.users.account.service.admin.UserAdminServiceImp;
import com.mariuszilinskas.streamix.users.account.service.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Test class for the Spring application context and bean configuration in the UserService application.
 */
@SpringBootTest
class AccountServiceApplicationTests {

    @Autowired
    private UserServiceImpl userService;

    @Autowired
    private UserAdminServiceImp userAdminService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserController userController;

    @Autowired
    private UserAdminController userAdminController;

    @Autowired
    private IdentityServiceGrpcClient identityServiceGrpcClient;

    @Autowired
    private GrpcConfig grpcConfig;

    @Autowired
    private OutboxRelayConfig outboxRelayConfig;

    @Autowired
    private AccountOutboxService accountOutboxService;

    @Autowired
    private KafkaConsumer kafkaConsumer;

    @Test
    void contextLoads() {
    }

    @Test
    void userServiceBeanLoads() {
        assertNotNull(userService, "User Service should have been auto-wired by Spring Context");
    }

    @Test
    void userAdminServiceBeanLoads() {
        assertNotNull(userAdminService, "User Admin Service should have been auto-wired by Spring Context");
    }

    @Test
    void userRepositoryBeanLoads() {
        assertNotNull(userRepository, "User Repository should have been auto-wired by Spring Context");
    }

    @Test
    void userControllerBeanLoads() {
        assertNotNull(userController, "User Controller should have been auto-wired by Spring Context");
    }

    @Test
    void userAdminControllerBeanLoads() {
        assertNotNull(
                userAdminController,
                "User Admin Controller should have been auto-wired by Spring Context"
        );
    }

    @Test
    void identityServiceGrpcClientBeanLoads() {
        assertNotNull(
                identityServiceGrpcClient,
                "Identity gRPC Client should have been auto-wired by Spring Context"
        );
    }

    @Test
    void grpcConfigBeanLoads() {
        assertNotNull(grpcConfig, "gRPC Config should have been auto-wired by Spring Context");
    }

    @Test
    void outboxRelayConfigBeanLoads() {
        assertNotNull(outboxRelayConfig, "Outbox Relay Config should have been auto-wired by Spring Context");
    }

    @Test
    void accountOutboxServiceBeanLoads() {
        assertNotNull(
                accountOutboxService,
                "Account Outbox Service should have been auto-wired by Spring Context"
        );
    }

    @Test
    void kafkaConsumerBeanLoads() {
        assertNotNull(kafkaConsumer, "Kafka Consumer should have been auto-wired by Spring Context");
    }

}
