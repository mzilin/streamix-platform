package com.mariuszilinskas.streamix.users.account.dto;

import com.mariuszilinskas.streamix.users.account.dto.response.InternalRegistrationResponse;

/**
 * Wraps the registration response alongside a flag indicating whether a new user was created
 * or an existing one was returned. */
public record RegistrationResult(
        InternalRegistrationResponse response,
        boolean created
) {}
