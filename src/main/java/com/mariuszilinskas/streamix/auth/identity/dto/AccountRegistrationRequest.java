package com.mariuszilinskas.streamix.auth.identity.dto;

import java.util.UUID;

public record AccountRegistrationRequest(
        UUID registrationId,
        String firstName,
        String lastName,
        String email,
        String country
) {}
