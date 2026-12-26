package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.RegistrationResult;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;

/**
 * Defines business operations for registering new users.
 */
public interface RegistrationService {

    RegistrationResult registerUser(InternalRegistrationRequest request);

}
