package com.mariuszilinskas.streamix.auth.session.service;

import java.util.UUID;

public interface RefreshTokenService {

    void createRefreshToken(UUID tokenId, UUID userId);

    boolean existsRefreshToken(UUID tokenId, UUID userId);

    boolean isBlacklisted(UUID tokenId);

    void rotateRefreshToken(UUID oldTokenId, UUID newTokenId, UUID userId);

    void deleteRefreshToken(UUID tokenId, UUID userId);

    void deleteUserRefreshTokens(UUID userId);

}
