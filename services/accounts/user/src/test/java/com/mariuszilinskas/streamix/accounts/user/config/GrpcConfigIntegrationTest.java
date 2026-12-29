package com.mariuszilinskas.streamix.accounts.user.config;

import com.mariuszilinskas.streamix.accounts.user.model.OutboxEvent;
import com.mariuszilinskas.streamix.messaging.service.KafkaOutboxService;
import com.netflix.appinfo.EurekaInstanceConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        properties = {
                "spring.datasource.url=jdbc:h2:mem:grpc;MODE=PostgreSQL;"
                        + "INIT=CREATE SCHEMA IF NOT EXISTS streamix_account"}
)
class GrpcConfigIntegrationTest {

    @Value("${spring.grpc.server.port}")
    private String configuredGrpcPort;

    @MockitoBean
    private KafkaOutboxService<OutboxEvent> outbox;

    @Test
    void publishesTheConfiguredGrpcPortInDiscovery(@Autowired EurekaInstanceConfig instance) {
        // Act & Assert
        assertEquals(configuredGrpcPort, instance.getMetadataMap().get("gRPC_port"));
    }

}
