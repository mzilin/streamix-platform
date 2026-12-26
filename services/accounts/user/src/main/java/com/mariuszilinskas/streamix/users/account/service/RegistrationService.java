package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.users.account.dto.RegistrationResult;
import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;

/**
 * Defines business operations for registering new users.
 */
public interface RegistrationService {

    RegistrationResult registerUser(InternalRegistrationRequest request);

}
