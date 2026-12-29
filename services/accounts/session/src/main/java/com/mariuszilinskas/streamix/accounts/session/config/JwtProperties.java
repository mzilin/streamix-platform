package com.mariuszilinskas.streamix.accounts.session.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
    String accessTokenSecret,
    String refreshTokenSecret,
    String environment
) {}
