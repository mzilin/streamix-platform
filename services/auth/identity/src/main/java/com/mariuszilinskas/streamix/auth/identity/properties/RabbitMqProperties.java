package com.mariuszilinskas.streamix.auth.identity.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rabbitmq")
public record RabbitMqProperties(
        String exchange,
        RoutingKeys routingKeys
) {
    public record RoutingKeys(
            String platformEmails
    ) {}
}
