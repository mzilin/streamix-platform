package com.mariuszilinskas.streamix.auth.identity.dto;

public record VerificationEmailRequest(
        String type,
        java.util.UUID userId,
        String firstName,
        String email,
        String verificationToken
) {}
