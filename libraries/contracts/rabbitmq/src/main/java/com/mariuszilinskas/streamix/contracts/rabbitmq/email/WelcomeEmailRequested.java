package com.mariuszilinskas.streamix.contracts.rabbitmq.email;

import java.util.UUID;

public record WelcomeEmailRequested(
    UUID userId,
    String firstName,
    String email
) {
    public static final String EVENT_TYPE = "email.welcome.requested";
}
