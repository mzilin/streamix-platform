package com.mariuszilinskas.streamix.auth.identity.service;

import java.util.UUID;

/**
 * Manages password reset tokens, including creation, consumption, and deletion.
 */
public interface ResetTokenService {

    String createResetToken(UUID userId);

    UUID consumeResetToken(String rawToken);

    void deleteUserResetTokens(UUID userId);

}
