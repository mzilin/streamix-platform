package com.mariuszilinskas.streamix.infra.gateway.properties;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "streamix.security")
public record SecurityProperties(String accessTokenSecret) {

    // TODO: fix this
    @Override
    public @NonNull String toString() {
        return "SecurityProperties[redacted]";
    }
}
