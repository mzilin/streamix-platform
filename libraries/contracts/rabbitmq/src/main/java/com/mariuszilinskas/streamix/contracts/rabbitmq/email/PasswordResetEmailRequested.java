package com.mariuszilinskas.streamix.contracts.rabbitmq.email;

import java.util.UUID;

public record PasswordResetEmailRequested(
    UUID userId,
    String firstName,
    String email,
    String resetToken
) {
    public static final String EVENT_TYPE = "email.password-reset.requested";
}
