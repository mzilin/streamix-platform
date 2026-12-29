package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;

import java.util.UUID;

/**
 * Stores and verifies account passwords.
 */
public interface PasswordService {

    void setupPassword(UUID userId, String passwordHash);

    void verifyPassword(PasswordVerificationRequest request);

}
