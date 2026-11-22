package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.*;

import java.util.UUID;

public interface PasswordService {

    void setupPassword(UUID userId, String passwordHash);

    void verifyPassword(PasswordVerificationRequest request);

    void requestPasswordRecovery(PasswordRecoveryRequest request);

    void resetPassword(PasswordResetRequest request);

    void updatePassword(UUID userId, PasswordUpdateRequest request);

    void deleteUserPasswords(UUID userId);

}
