package com.mariuszilinskas.streamix.accounts.user.service;

import java.util.UUID;

/**
 * Rotates and consumes password reset tokens within the caller's transaction.
 */
public interface ResetTokenService {

    void rotateResetToken(UUID userId, String rawToken);

    UUID consumeResetToken(String rawToken);

    void deleteUserResetTokens(UUID userId);

}
