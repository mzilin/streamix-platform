package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Stores a short-lived, hashed password-reset token for a user.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "reset_tokens", schema = "streamix_identity")
public class ResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    public ResetToken(UUID userId, String tokenHash, Instant expiryDate) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expiryDate = expiryDate;
    }

    public void rotate(String tokenHash, Instant expiryDate) {
        this.tokenHash = tokenHash;
        this.expiryDate = expiryDate;
    }

    public boolean isExpired() {
        return !expiryDate.isAfter(Instant.now());
    }

}
