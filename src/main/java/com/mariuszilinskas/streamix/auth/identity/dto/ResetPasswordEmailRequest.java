package com.mariuszilinskas.streamix.auth.identity.dto;

public record ResetPasswordEmailRequest(
        String type,
        java.util.UUID userId,
        String firstName,
        String email,
        String resetToken
) {}
