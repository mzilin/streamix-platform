package com.mariuszilinskas.streamix.auth.identity.repository;

import com.mariuszilinskas.streamix.auth.identity.model.Password;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for managing Password entities. Supports standard CRUD operations.
 *
 * @author Marius Zilinskas
 */
@Repository
public interface PasswordRepository extends JpaRepository<Password, UUID> {

    Optional<Password> findByUserId(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM Password p
        WHERE p.userId = :userId
        """)
    Optional<Password> findByUserIdForUpdate(@Param("userId") UUID userId);

    void deleteByUserId(UUID userId);

}
