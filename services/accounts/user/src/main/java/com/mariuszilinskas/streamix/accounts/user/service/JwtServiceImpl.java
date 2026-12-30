package com.mariuszilinskas.streamix.accounts.user.service;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
public class JwtServiceImpl implements JwtService {

    private static final String PRODUCTION_ENV = "prod";
    private static final String ACCESS_TOKEN_NAME = "vsp_access";
    private static final String REFRESH_TOKEN_NAME = "vsp_refresh";
    private static final Duration ACCESS_TOKEN_MAX_AGE = Duration.ofMinutes(15);
    private static final Duration REFRESH_TOKEN_MAX_AGE = Duration.ofDays(7);

    private final String environment;

    public JwtServiceImpl(@Value("${app.environment:production}") String environment) {
        this.environment = environment;
    }

    @Override
    public void setAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                buildCookie(ACCESS_TOKEN_NAME, accessToken, ACCESS_TOKEN_MAX_AGE).toString());
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                buildCookie(REFRESH_TOKEN_NAME, refreshToken, REFRESH_TOKEN_MAX_AGE).toString());
        log.info("Auth cookies set");
    }

    private ResponseCookie buildCookie(String name, String value, Duration maxAge) {
        boolean secure = PRODUCTION_ENV.equals(environment);
        return ResponseCookie.from(name, value)
                .path("/")
                .maxAge(maxAge)
                .httpOnly(true)
                .secure(secure)
                .sameSite(secure ? "None" : "Lax")
                .build();
    }

}
