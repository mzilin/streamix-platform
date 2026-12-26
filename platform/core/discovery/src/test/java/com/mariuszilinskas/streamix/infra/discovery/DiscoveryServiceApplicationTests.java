package com.mariuszilinskas.streamix.infra.discovery;

import com.netflix.eureka.EurekaServerContext;
import com.netflix.eureka.registry.PeerAwareInstanceRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertSame;

@SpringBootTest
class DiscoveryServiceApplicationTests {

    private final ApplicationContext context;

    @Autowired
    DiscoveryServiceApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresEurekaServerRegistry() {
        // Act & Assert
        assertSame(
                context.getBean(PeerAwareInstanceRegistry.class),
                context.getBean(EurekaServerContext.class).getRegistry()
        );
    }

}
