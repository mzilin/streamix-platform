package com.mariuszilinskas.streamix.auth.identity.repository;

import com.mariuszilinskas.streamix.auth.identity.model.ResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResetTokenRepository extends JpaRepository<ResetToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ResetToken> findByTokenHash(String tokenHash);

    Optional<ResetToken> findByUserId(UUID userId);

    @Modifying
    @Query("""
            DELETE FROM ResetToken rt
            WHERE rt.userId = :userId
            """)
    void deleteByUserId(@Param("userId") UUID userId);

}
