package com.mariuszilinskas.streamix.accounts.user.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(
    Topics topics,
    Groups groups
) {
    public record Topics(
        String userRegistered,
        String userDeletionRequested,
        String userDeleted
    ) {}

    public record Groups(String userDeletion) {}
}
