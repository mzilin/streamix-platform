package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;

import java.util.UUID;

/**
 * Manages the account lifecycle, including registration, email verification, and deletion.
 */
public interface AccountService {

    RegistrationResponse register(RegistrationRequest request);

    void verifyEmail(String rawToken);

    void requestDeletion(UUID userId, AccountDeletionRequest request);

}
