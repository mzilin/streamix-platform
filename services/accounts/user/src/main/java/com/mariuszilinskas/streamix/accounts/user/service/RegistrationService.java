package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.RegistrationResult;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.response.RegistrationResponse;

/**
 * Defines business operations for registering new users and verifying their email addresses.
 */
public interface RegistrationService {

    RegistrationResponse register(RegistrationRequest request);

    RegistrationResult registerUser(InternalRegistrationRequest request);

    void verifyEmail(String rawToken);

}
