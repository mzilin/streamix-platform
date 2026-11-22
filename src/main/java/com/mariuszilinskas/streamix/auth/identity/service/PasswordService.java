package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.*;

import java.util.UUID;

/**
 * Manages password lifecycle including setup, verification, recovery, reset, and deletion.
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
