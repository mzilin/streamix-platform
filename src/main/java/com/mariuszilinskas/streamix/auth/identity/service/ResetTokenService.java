package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.model.ResetToken;

import java.util.UUID;

/**
 * Manages password reset tokens, including creation, lookup, and expiry-based cleanup.
 */
public interface ResetTokenService {

    String createResetToken(UUID userId);

    ResetToken findResetToken(String rawToken);;

    void deleteUserResetTokens(UUID userid);

}
