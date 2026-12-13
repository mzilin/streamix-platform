package com.mariuszilinskas.streamix.auth.session;

import com.mariuszilinskas.streamix.auth.session.controller.SessionController;
import com.mariuszilinskas.streamix.auth.session.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class SessionServiceApplicationTests {

    // ------------------------ Services ----------------------------

    @Autowired
    private SessionServiceImpl authService;

    @Autowired
    private JwtServiceImpl jwtService;

    @Autowired
    private RefreshTokenServiceImpl refreshTokenService;

    @Autowired
    private UserServiceImpl userService;

    // ---------------------- Redis ---------------------------------

    @Autowired
    private StringRedisTemplate redisTemplate;

    // ----------------------- Controllers --------------------------

    @Autowired
    private SessionController sessionController;

    // --------------------------------------------------------------

    @Test
    void contextLoads() {
    }

    // ------------------------ Services ----------------------------

    @Test
    void authServiceBeanLoads() {
        assertNotNull(authService, "Auth Service should have been auto-wired by Spring Context");
    }

    @Test
    void jwtServiceBeanLoads() {
        assertNotNull(jwtService, "Jwt Service should have been auto-wired by Spring Context");
    }

    @Test
    void refreshTokenServiceBeanLoads() {
        assertNotNull(refreshTokenService, "Refresh Token Service should have been auto-wired by Spring Context");
    }

    @Test
    void userServiceBeanLoads() {
        assertNotNull(userService, "User Service should have been auto-wired by Spring Context");
    }

    // ---------------------- Redis ---------------------------------

    @Test
    void redisTemplateBeanLoads() {
        assertNotNull(redisTemplate, "Redis Template should have been auto-wired by Spring Context");
    }

    // ----------------------- Controllers --------------------------

    @Test
    void authControllerBeanLoads() {
        assertNotNull(sessionController, "Auth Controller should have been auto-wired by Spring Context");
    }

}
