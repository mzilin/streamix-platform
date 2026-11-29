package com.mariuszilinskas.streamix.auth.identity.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataDeletionServiceImpl implements DataDeletionService {

    private final PasswordService passwordService;
    private final ResetTokenService resetTokenService;

    @Override
    @Transactional
    public void deleteUserAuthData(UUID userId) {
        log.info("Deleting all Auth Data for User [userId: '{}']", userId);

        passwordService.deleteUserPasswords(userId);
        resetTokenService.deleteUserResetTokens(userId);
    }

}
