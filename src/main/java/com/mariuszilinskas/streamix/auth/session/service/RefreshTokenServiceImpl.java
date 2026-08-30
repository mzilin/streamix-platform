package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.util.SessionUtils;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service implementation for managing refresh tokens in Redis.
 *
 * @author Marius Zilinskas
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final Logger logger = LoggerFactory.getLogger(RefreshTokenServiceImpl.class);
    private static final String ACTIVE_KEY_PREFIX = "refresh:";
    private static final String BLACKLIST_KEY_PREFIX = "blacklist:";
    private static final Duration REFRESH_TOKEN_TTL = Duration.ofMillis(SessionUtils.REFRESH_TOKEN_EXPIRATION_MILLIS);
    private static final int SCAN_BATCH_SIZE = 100;

    private final StringRedisTemplate redisTemplate;

    private String activeKey(UUID userId, UUID tokenId) {
        return ACTIVE_KEY_PREFIX + userId + ":" + tokenId;
    }

    private String blacklistKey(UUID tokenId) {
        return BLACKLIST_KEY_PREFIX + tokenId;
    }

    private String userKeyPattern(UUID userId) {
        return ACTIVE_KEY_PREFIX + userId + ":*";
    }

    @Override
    public void createRefreshToken(UUID tokenId, UUID userId) {
        redisTemplate.opsForValue().set(activeKey(userId, tokenId), "1", REFRESH_TOKEN_TTL);
        logger.info("Refresh token stored for User [userId: '{}']", userId);
    }

    @Override
    public boolean existsRefreshToken(UUID tokenId, UUID userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(activeKey(userId, tokenId)));
    }

    @Override
    public boolean isBlacklisted(UUID tokenId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey(tokenId)));
    }

    @Override
    public void rotateRefreshToken(UUID oldTokenId, UUID newTokenId, UUID userId) {
        String oldKey = activeKey(userId, oldTokenId);
        String newKey = activeKey(userId, newTokenId);
        String blacklistOldKey = blacklistKey(oldTokenId);

        List<Object> result = redisTemplate.execute(rotationTransaction(oldKey, blacklistOldKey, newKey));

        if (result == null || result.isEmpty()) {
            logger.error("Token rotation transaction failed for user [userId: '{}']", userId);
            throw new IllegalStateException("Token rotation transaction failed");
        }

        logger.info("Refresh token rotated for User [userId: '{}']", userId);
    }

    private SessionCallback<List<Object>> rotationTransaction(String oldKey, String blacklistOldKey, String newKey) {
        return new SessionCallback<>() {
            @Override
            @SuppressWarnings({"unchecked", "NullableProblems"})
            public List<Object> execute(RedisOperations operations) {
                operations.multi();
                operations.delete(oldKey);
                operations.opsForValue().set(blacklistOldKey, "1", REFRESH_TOKEN_TTL);
                operations.opsForValue().set(newKey, "1", REFRESH_TOKEN_TTL);
                return operations.exec();
            }
        };
    }

    @Override
    public void deleteRefreshToken(UUID tokenId, UUID userId) {
        redisTemplate.delete(activeKey(userId, tokenId));
        logger.info("Refresh token [tokenId: '{}'] deleted for User [userId: '{}']", tokenId, userId);
    }

    @Override
    public void deleteUserRefreshTokens(UUID userId) {
        logger.info("Deleting all refresh tokens for User [userId: '{}']", userId);
        scanAndDelete(userKeyPattern(userId));
    }

    private void scanAndDelete(String pattern) {
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(SCAN_BATCH_SIZE).build();
        List<String> batch = new ArrayList<>(SCAN_BATCH_SIZE);
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                batch.add(cursor.next());
                if (batch.size() == SCAN_BATCH_SIZE) {
                    redisTemplate.delete(batch);
                    batch.clear();
                }
            }
        }
        if (!batch.isEmpty()) {
            redisTemplate.delete(batch);
        }
    }

}
