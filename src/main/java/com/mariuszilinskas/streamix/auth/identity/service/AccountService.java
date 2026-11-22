package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.model.VerificationToken;

import java.time.Instant;
import java.util.UUID;

public interface AccountService {

    RegistrationResponse register(RegistrationRequest request);

    VerificationToken createToken(UUID userId, String tokenHash, String firstName, String email, Instant expiresAt);

    void verifyEmail(String rawToken);

    void requestDeletion(AccountDeletionRequest request);

}
