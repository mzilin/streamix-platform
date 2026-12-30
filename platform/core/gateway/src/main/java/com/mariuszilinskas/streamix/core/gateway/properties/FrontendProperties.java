package com.mariuszilinskas.streamix.core.gateway.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "frontend")
public record FrontendProperties(
    String baseUrl,
    String allowedOrigins
) {}
