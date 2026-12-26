package com.mariuszilinskas.streamix.core.gateway;

import com.mariuszilinskas.streamix.core.gateway.config.CorsConfig;
import com.mariuszilinskas.streamix.core.gateway.config.GatewayConfig;
import com.mariuszilinskas.streamix.core.gateway.config.SecurityConfig;
import com.mariuszilinskas.streamix.core.gateway.filter.AuthenticationFilter;
import com.mariuszilinskas.streamix.core.gateway.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest
class GatewayApplicationTests {

    private final ApplicationContext context;

    @Autowired
    GatewayApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresGatewayRouting() {
        // Act & Assert
        assertAll(() -> context.getBean(CorsConfig.class), () -> context.getBean(GatewayConfig.class));
    }

    @Test
    void wiresGatewaySecurity() {
        // Act & Assert
        assertAll(
                () -> context.getBean(SecurityConfig.class),
                () -> context.getBean(AuthenticationFilter.class),
                () -> context.getBean(JwtService.class)
        );
    }

}
