package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.SetupCredentialsRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CredentialServiceImpl implements CredentialService {

    private static final Logger logger = LoggerFactory.getLogger(CredentialServiceImpl.class);

    private final PasswordService passwordService;
    private final PasscodeService passcodeService;

    @Override
    @Transactional
    public void setupCredentials(SetupCredentialsRequest request) {
        passwordService.setupPassword(request.userId(), request.password());
        passcodeService.createPasscode(request.userId(), request.firstName(), request.email());

        logger.info("Credentials successfully created for User [userId: '{}']", request.userId());
    }

}
