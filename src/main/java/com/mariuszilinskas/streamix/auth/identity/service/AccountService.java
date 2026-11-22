package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;

public interface AccountService {

    RegistrationResponse register(RegistrationRequest request);

    void verifyEmail(String rawToken);

    void requestDeletion(AccountDeletionRequest request);

}
