package com.mariuszilinskas.streamix.accounts.user.grpc;

import com.mariuszilinskas.streamix.accounts.user.dto.request.CreateUserRequest;
import com.mariuszilinskas.streamix.accounts.user.service.UserService;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByEmailRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByUserIdRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyClientInterceptor;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import io.grpc.ClientInterceptors;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.grpc.server.lifecycle.GrpcServerLifecycle;

import java.util.Map;
import java.util.UUID;

import static com.mariuszilinskas.streamix.catalog.StreamixService.ACCOUNTS_SESSION;
import static com.mariuszilinskas.streamix.catalog.StreamixService.ACCOUNTS_USER;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
    properties = {
    "spring.datasource.url=jdbc:h2:mem:grpc;MODE=PostgreSQL;" + "INIT=CREATE SCHEMA IF NOT EXISTS streamix_account"})
class UserGrpcServiceIntegrationTest {

    @Value("${streamix.security.inbound-keys.accounts-session}")
    private String sessionApiKey;

    @Autowired
    private UserService userService;

    private ManagedChannel channel;
    private UserServiceGrpc.UserServiceBlockingStub users;

    @BeforeEach
    void setUp(@Autowired GrpcServerLifecycle server) {
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort()).usePlaintext().build();
        var properties = new SecurityProperties(null, Map.of(ACCOUNTS_USER.id(), sessionApiKey));
        var keys = new OutboundApiKeyServiceImpl(ACCOUNTS_SESSION, properties);
        var interceptor = new GrpcApiKeyClientInterceptor(ACCOUNTS_USER, keys);
        var authenticatedChannel = ClientInterceptors.intercept(channel, interceptor);
        users = UserServiceGrpc.newBlockingStub(authenticatedChannel);
    }

    @AfterEach
    void disconnect() {
        channel.shutdownNow();
    }

    @Test
    void sessionCanReadRegisteredUsers() {
        // Arrange
        String email = UUID.randomUUID() + "@example.org";
        String userId = userService.createUser(new CreateUserRequest("Alex", "Smith", email, "GB")).toString();
        var authById = GetAuthDetailsByUserIdRequest.newBuilder().setUserId(userId).build();
        var authByEmail = GetAuthDetailsByEmailRequest.newBuilder().setEmail(email).build();

        // Act
        var byId = users.withDeadlineAfter(5, SECONDS).getAuthDetailsByUserId(authById);
        var byEmail = users.withDeadlineAfter(5, SECONDS).getAuthDetailsByEmail(authByEmail);

        // Assert
        assertEquals(UserStatus.USER_STATUS_PENDING, byId.getStatus());
        assertEquals(byId, byEmail);
        assertEquals(userId, byId.getUserId());
    }

}
