package com.mariuszilinskas.streamix.accounts.user.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rabbitmq")
public record RabbitMqProperties(
    String exchange,
    RoutingKeys routingKeys
) {
    public record RoutingKeys(String platformEmails) {}
}
