package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.response.RegistrationResponse;

/**
 * Defines business operations for registering new users and verifying their email addresses.
 */
public interface RegistrationService {

    RegistrationResponse registerUser(RegistrationRequest request);

    void verifyEmail(String rawToken);

}
