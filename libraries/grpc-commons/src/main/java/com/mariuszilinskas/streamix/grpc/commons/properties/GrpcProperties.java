package com.mariuszilinskas.streamix.grpc.commons.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "streamix.grpc")
public record GrpcProperties(
    @DefaultValue("5000")
    long deadlineMs) {

    public GrpcProperties {
        if (deadlineMs <= 0) {
            throw new IllegalArgumentException("streamix.grpc.deadline-ms must be positive");
        }
    }

}
