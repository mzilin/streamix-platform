package com.mariuszilinskas.streamix.auth.identity.repository;

import com.mariuszilinskas.streamix.auth.identity.model.VerificationToken;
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

    /**
     * Acquires a pessimistic write lock to prevent concurrent token consumption.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t
        FROM VerificationToken t
        WHERE t.tokenHash = :tokenHash
        """)
    Optional<VerificationToken> findByTokenHash(String tokenHash);

    Optional<VerificationToken> findByUserId(UUID userId);

    /**
     * Inserts or replaces the verification token for the given user in a single atomic operation.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO streamix_identity.verification_tokens
                (user_id, token_hash, first_name, email, expires_at, created_at)
            VALUES (:userId, :tokenHash, :firstName, :email, :expiresAt, NOW())
            ON CONFLICT (user_id)
            DO UPDATE SET
                token_hash = EXCLUDED.token_hash,
                first_name = EXCLUDED.first_name,
                email = EXCLUDED.email,
                expires_at = EXCLUDED.expires_at,
                created_at = NOW()
            """,
            nativeQuery = true
    )
    void upsert(
            @Param("userId") UUID userId,
            @Param("tokenHash") String tokenHash,
            @Param("firstName") String firstName,
            @Param("email") String email,
            @Param("expiresAt") Instant expiresAt
    );

    void deleteByUserId(UUID userId);

}
