package com.mariuszilinskas.streamix.users.account.grpc;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.contracts.grpc.user.*;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyClientInterceptor;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import com.mariuszilinskas.streamix.users.account.model.OutboxEvent;
import io.grpc.Channel;
import io.grpc.ClientInterceptors;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.grpc.server.lifecycle.GrpcServerLifecycle;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;
import java.util.UUID;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_SESSION;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:grpc;MODE=PostgreSQL;"
                + "INIT=CREATE SCHEMA IF NOT EXISTS streamix_account"
})
abstract class AccountGrpcTestSupport {

    @Value("${streamix.security.inbound-keys.auth-identity}")
    private String identityApiKey;

    @Value("${streamix.security.inbound-keys.auth-session}")
    String sessionApiKey;

    @MockitoBean
    KafkaOutboxService<OutboxEvent> outbox;

    ManagedChannel channel;
    RegistrationServiceGrpc.RegistrationServiceBlockingStub identityRegistration;
    Channel sessionChannel;
    RegisterUserRequest request;

    @BeforeEach
    void setUp(@Autowired GrpcServerLifecycle server) {
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort())
                .usePlaintext().build();
        identityRegistration = RegistrationServiceGrpc.newBlockingStub(
                caller(AUTH_IDENTITY, identityApiKey)
        );
        sessionChannel = caller(AUTH_SESSION, sessionApiKey);

        var registrationId = UUID.randomUUID();
        request = RegisterUserRequest.newBuilder()
                .setRegistrationId(registrationId.toString())
                .setFirstName("Alex")
                .setLastName("Smith")
                .setEmail(registrationId + "@example.org")
                .setCountry("GB")
                .build();
    }

    @AfterEach
    void disconnect() {
        channel.shutdownNow();
    }

    Channel caller(StreamixService service, String key) {
        var target = StreamixService.USERS_ACCOUNT;
        var properties = new SecurityProperties(null, Map.of(target.id(), key));
        var keys = new OutboundApiKeyServiceImpl(service, properties);
        return ClientInterceptors.intercept(channel, new GrpcApiKeyClientInterceptor(target, keys));
    }
}
