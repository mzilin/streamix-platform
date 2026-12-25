package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.users.account.dto.RegistrationResult;

/**
 * Defines business operations for registering new users.
 */
public interface RegistrationService {

    RegistrationResult registerUser(InternalRegistrationRequest request);

}
