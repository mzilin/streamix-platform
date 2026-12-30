package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordRecoveryRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordResetRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordUpdateRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordVerificationRequest;

import java.util.UUID;

/**
 * Stores and verifies account passwords and handles recovery, reset, and change.
 */
public interface PasswordService {

    void setupPassword(UUID userId, String passwordHash);

    void verifyPassword(PasswordVerificationRequest request);

    void requestPasswordRecovery(PasswordRecoveryRequest request);

    void resetPassword(PasswordResetRequest request);

    void updatePassword(UUID userId, PasswordUpdateRequest request);
    
    void disablePassword(UUID userId);

    void deleteUserPasswords(UUID userId);

}
