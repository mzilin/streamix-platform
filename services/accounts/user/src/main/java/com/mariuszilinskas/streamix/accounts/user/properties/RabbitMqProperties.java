package com.mariuszilinskas.streamix.accounts.user.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rabbitmq")
public record RabbitMqProperties(String exchange, Queues queues, RoutingKeys routingKeys) {

    public record Queues(String verifyAccount, String updateLastActive) {}

    public record RoutingKeys(String verifyAccount, String createCredentials, String profileSetup,
            String platformEmails, String resetPasscode, String updateLastActive, String deleteUserData) {}
}
