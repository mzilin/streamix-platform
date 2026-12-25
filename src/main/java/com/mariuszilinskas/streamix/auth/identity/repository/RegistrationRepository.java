package com.mariuszilinskas.streamix.auth.identity.repository;

import com.mariuszilinskas.streamix.auth.identity.model.Registration;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, UUID> {

    Optional<Registration> findByUserId(UUID userId);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.emailHash = :emailHash AND r.state IN (
                ACCOUNT_CREATED, VERIFICATION_PENDING, DUPLICATE_IGNORED,
                INITIATED, FAILED_REQUIRES_RECONCILIATION
            )
            ORDER BY CASE
                WHEN r.state = ACCOUNT_CREATED THEN 0
                WHEN r.state = VERIFICATION_PENDING THEN 1
                WHEN r.state = DUPLICATE_IGNORED THEN 3
                ELSE 2 END, r.createdAt, r.id
            """)
    List<Registration> findResumableOrBlocking(@Param("emailHash") String emailHash, Pageable page);

    @Query(value = """
            SELECT 1 FROM pg_advisory_xact_lock(
                hashtextextended('streamix_identity.registration:' || :emailHash, 0)
            )
            """, nativeQuery = true)
    int lockEmailRegistration(@Param("emailHash") String emailHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.id = :id")
    Optional<Registration> lockById(@Param("id") UUID id);

}
