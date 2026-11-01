package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * This entity describes Passcodes used for user account verification.
 *
 * @author Marius Zilinskas
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "passcodes", schema = "streamix_identity")
public class Passcode extends AbstractCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "passcode_hash", nullable = false)
    private String passcodeHash;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    public Passcode(UUID userId) {
        this.userId = userId;
    }

    public void updatePasscode(String passcodeHash, Instant expiryDate) {
        this.passcodeHash = passcodeHash;
        this.expiryDate = expiryDate;
        resetFailedAttempts();
    }

    public boolean isExpired() {
        return !expiryDate.isAfter(Instant.now());
    }

}
