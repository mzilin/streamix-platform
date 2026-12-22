package com.mariuszilinskas.streamix.auth.session;

import com.mariuszilinskas.streamix.auth.session.client.UserServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.session.controller.SessionController;
import com.mariuszilinskas.streamix.auth.session.service.JwtService;
import com.mariuszilinskas.streamix.auth.session.service.RefreshTokenService;
import com.mariuszilinskas.streamix.auth.session.service.SessionService;
import com.mariuszilinskas.streamix.auth.session.service.TokenServiceGrpcService;
import com.mariuszilinskas.streamix.auth.session.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.junit.jupiter.api.Assertions.assertAll;

@SpringBootTest
class SessionServiceApplicationTests {

    private final ApplicationContext context;

    @Autowired
    SessionServiceApplicationTests(ApplicationContext context) {
        this.context = context;
    }

    @Test
    void wiresSessionServices() {
        // Act & Assert
        assertAll(
                () -> context.getBean(JwtService.class),
                () -> context.getBean(RefreshTokenService.class),
                () -> context.getBean(SessionService.class),
                () -> context.getBean(UserService.class)
        );
    }

    @Test
    void wiresSessionRedis() {
        // Act & Assert
        context.getBean(StringRedisTemplate.class);
    }

    @Test
    void wiresSessionTransports() {
        // Act & Assert
        assertAll(
                () -> context.getBean(SessionController.class),
                () -> context.getBean(TokenServiceGrpcService.class),
                () -> context.getBean(UserServiceGrpcClient.class)
        );
    }

}
