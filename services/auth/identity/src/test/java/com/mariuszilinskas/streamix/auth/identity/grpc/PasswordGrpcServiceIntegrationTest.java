package com.mariuszilinskas.streamix.auth.identity.grpc;

import com.mariuszilinskas.streamix.auth.identity.service.PasswordService;
import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.auth.VerifyPasswordRequest;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyClientInterceptor;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import io.grpc.Channel;
import io.grpc.ClientInterceptors;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.grpc.server.lifecycle.GrpcServerLifecycle;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:grpc;MODE=PostgreSQL;"
                + "INIT=CREATE SCHEMA IF NOT EXISTS streamix_identity"
})
class PasswordGrpcServiceIntegrationTest {

    @Value("${streamix.security.inbound-keys.users-account}")
    private String accountApiKey;

    @MockitoBean
    private DiscoveryClient discovery;

    private ManagedChannel channel;
    private PasswordServiceGrpc.PasswordServiceBlockingStub stub;
    private VerifyPasswordRequest request;

    @BeforeEach
    void setUp(
            @Autowired GrpcServerLifecycle server,
            @Autowired PasswordService passwords,
            @Autowired PasswordEncoder encoder
    ) {
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort())
                .usePlaintext().build();
        stub = PasswordServiceGrpc.newBlockingStub(caller("users-account", accountApiKey));

        UUID id = UUID.randomUUID();
        String password = "test-only Password1!";
        passwords.setupPassword(id, encoder.encode(password));
        request = VerifyPasswordRequest.newBuilder()
                .setUserId(id.toString()).setPassword(password).build();
    }

    @AfterEach
    void disconnect() {
        channel.shutdownNow();
    }

    @Test
    void acceptsTheStoredPassword() {
        // Act & Assert
        assertDoesNotThrow(() -> {
            stub.withDeadlineAfter(5, TimeUnit.SECONDS).verifyPassword(request);
        });
    }

    @Test
    void rejectsAnIncorrectPassword() {
        // Arrange
        var invalid = request.toBuilder().setPassword("wrong").build();
        var verification = stub.withDeadlineAfter(5, TimeUnit.SECONDS);

        // Act & Assert
        var error = assertThrows(
                StatusRuntimeException.class,
                () -> verification.verifyPassword(invalid)
        );
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
        assertEquals("Invalid credentials", error.getStatus().getDescription());
    }

    private Channel caller(String name, String key) {
        var target = StreamixService.AUTH_IDENTITY;
        var properties = new SecurityProperties(null, Map.of(target.id(), key));
        var keys = new OutboundApiKeyServiceImpl(StreamixService.fromId(name), properties);
        return ClientInterceptors.intercept(channel, new GrpcApiKeyClientInterceptor(target, keys));
    }
}
