package com.mariuszilinskas.streamix.auth.identity.dto;

import com.mariuszilinskas.streamix.auth.identity.model.PlatformEmailType;

import java.util.UUID;

public record ResetPasswordEmailRequest(
        PlatformEmailType type,
        UUID userId,
        String firstName,
        String email,
        String resetToken
) {}
