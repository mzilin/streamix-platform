package com.mariuszilinskas.streamix.auth.identity.dto;

import java.util.UUID;

public record AccountRegistrationResponse(
        UUID userId,
        String email,
        String firstName
) {}
