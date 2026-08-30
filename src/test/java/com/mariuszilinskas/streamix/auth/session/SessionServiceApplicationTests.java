package com.mariuszilinskas.streamix.auth.session;

import com.mariuszilinskas.streamix.auth.session.client.AccountFeignClient;
import com.mariuszilinskas.streamix.auth.session.config.FeignConfig;
import com.mariuszilinskas.streamix.auth.session.controller.SessionController;
import com.mariuszilinskas.streamix.auth.session.repository.RefreshTokenRepository;
import com.mariuszilinskas.streamix.auth.session.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Test class for the Spring application context and bean configuration in the AuthService application.
 */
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

    // ---------------------- Repositories --------------------------

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    // ----------------------- Controllers --------------------------

    @Autowired
    private SessionController sessionController;

    // ------------------------- Other ------------------------------

    @Autowired
    private AccountFeignClient accountFeignClient;

    @Autowired
    private FeignConfig feignConfig;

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

    // ---------------------- Repositories --------------------------

    @Test
    void refreshTokenRepositoryBeanLoads() {
        assertNotNull(refreshTokenRepository, "Refresh Token Repository should have been auto-wired by Spring Context");
    }

    // ----------------------- Controllers --------------------------

    @Test
    void authControllerBeanLoads() {
        assertNotNull(sessionController, "Auth Controller should have been auto-wired by Spring Context");
    }

    // ------------------------- Other ------------------------------

    @Test
    void userFeignClientBeanLoads() {
        assertNotNull(accountFeignClient, "User Feign Client should have been auto-wired by Spring Context");
    }

    @Test
    void feignConfigBeanLoads() {
        assertNotNull(feignConfig, "Feign Config should have been auto-wired by Spring Context");
    }

}
