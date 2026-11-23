package com.mariuszilinskas.streamix.users.account.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(
        Topics topics,
        Groups groups
) {

    public record Topics(
            String userRegistered,
            String identityVerified
    ) {}

    public record Groups(
            String identityVerification,
            String userDeletion
    ) {}
}