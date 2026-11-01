package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.SetupCredentialsRequest;

public interface CredentialService {

    void setupCredentials(SetupCredentialsRequest request);

}
