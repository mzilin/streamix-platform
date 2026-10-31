package com.mariuszilinskas.streamix.auth.identity.dto;

public record WelcomeEmailRequest(
        String type,
        java.util.UUID userId,
        String firstName,
        String email
) {}
