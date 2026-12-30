package com.mariuszilinskas.streamix.accounts.user.repository;

import com.mariuszilinskas.streamix.accounts.user.model.ResetToken;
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
public interface ResetTokenRepository extends JpaRepository<ResetToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ResetToken> findByTokenHash(String tokenHash);

    Optional<ResetToken> findByUserId(UUID userId);

    @Modifying
    @Query(value = """
            INSERT INTO streamix_account.reset_tokens (id, user_id, token_hash, expiry_date)
            VALUES (:id, :userId, :tokenHash, :expiryDate)
            ON CONFLICT (user_id)
            DO UPDATE SET token_hash = EXCLUDED.token_hash, expiry_date = EXCLUDED.expiry_date
            """, nativeQuery = true)
    void upsert(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("tokenHash") String tokenHash,
            @Param("expiryDate") Instant expiryDate
    );

    @Modifying
    @Query("""
            DELETE FROM ResetToken rt
            WHERE rt.userId = :userId
            """)
    void deleteByUserId(@Param("userId") UUID userId);

}
