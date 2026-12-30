package com.mariuszilinskas.streamix.accounts.user.repository;

import com.mariuszilinskas.streamix.accounts.user.model.VerificationToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {

    @Query("""
            SELECT t.userId AS userId, t.encryptedEmail AS encryptedEmail
            FROM VerificationToken t
            WHERE t.tokenHash = :tokenHash AND t.expiresAt > :now
            """)
    Optional<VerificationEmailSnapshot> findUnexpiredEmail(
            @Param("tokenHash") String tokenHash,
            @Param("now") Instant now
    );

    /**
     * Acquires a pessimistic write lock to prevent concurrent token consumption.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM VerificationToken t
            WHERE t.tokenHash = :tokenHash
            """)
    Optional<VerificationToken> findByTokenHash(@Param("tokenHash") String tokenHash);

    Optional<VerificationToken> findByUserId(UUID userId);

    /**
     * Inserts or replaces the verification token for the given user in a single atomic operation.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO streamix_account.verification_tokens
                (user_id, token_hash, encrypted_first_name, encrypted_email, expires_at, created_at)
            VALUES (:userId, :tokenHash, :encryptedFirstName, :encryptedEmail, :expiresAt, NOW())
            ON CONFLICT (user_id)
            DO UPDATE SET
                token_hash = EXCLUDED.token_hash,
                encrypted_first_name = EXCLUDED.encrypted_first_name,
                encrypted_email = EXCLUDED.encrypted_email,
                expires_at = EXCLUDED.expires_at,
                created_at = NOW()
            """, nativeQuery = true)
    void upsert(
            @Param("userId") UUID userId,
            @Param("tokenHash") String tokenHash,
            @Param("encryptedFirstName") String encryptedFirstName,
            @Param("encryptedEmail") String encryptedEmail,
            @Param("expiresAt") Instant expiresAt
    );

    void deleteByUserId(UUID userId);

    interface VerificationEmailSnapshot {

        UUID getUserId();

        String getEncryptedEmail();

    }

}
