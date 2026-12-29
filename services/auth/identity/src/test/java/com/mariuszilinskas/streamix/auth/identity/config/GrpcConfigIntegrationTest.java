package com.mariuszilinskas.streamix.auth.identity.config;

import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegistrationServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        properties = {
                "spring.datasource.url=jdbc:h2:mem:grpc;MODE=PostgreSQL;"
                        + "INIT=CREATE SCHEMA IF NOT EXISTS streamix_identity"}
)
class GrpcConfigIntegrationTest {

    @MockitoBean
    private DiscoveryClient discovery;

    @Test
    void sharesOnlyTheAccountChannel(
            @Autowired UserServiceGrpc.UserServiceBlockingStub users,
            @Autowired RegistrationServiceGrpc.RegistrationServiceBlockingStub registrations,
            @Autowired TokenServiceGrpc.TokenServiceBlockingStub tokens
    ) {
        // Act & Assert
        assertSame(users.getChannel(), registrations.getChannel());
        assertNotSame(users.getChannel(), tokens.getChannel());
    }

}
