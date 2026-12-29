package com.mariuszilinskas.streamix.accounts.user.dto;

import java.util.UUID;

public record UpdateEmailResponse(
    UUID userId,
    String email,
    boolean isEmailVerified
) {}
