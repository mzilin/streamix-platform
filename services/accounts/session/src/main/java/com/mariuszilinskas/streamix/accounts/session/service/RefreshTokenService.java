package com.mariuszilinskas.streamix.accounts.session.service;

import java.util.UUID;

/**
 * Manages refresh token storage, rotation, blacklisting, and deletion in Redis.
 */
public interface RefreshTokenService {

    void createRefreshToken(UUID tokenId, UUID userId);

    boolean existsRefreshToken(UUID tokenId, UUID userId);

    boolean isBlacklisted(UUID tokenId);

    void rotateRefreshToken(UUID oldTokenId, UUID newTokenId, UUID userId);

    void deleteRefreshToken(UUID tokenId, UUID userId);

    void deleteUserRefreshTokens(UUID userId);

}
