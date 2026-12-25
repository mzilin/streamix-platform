package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Stores a hashed email-verification token with encrypted user details, valid for 24 hours.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "verification_tokens", schema = "streamix_identity")
public class VerificationToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "first_name", nullable = false, columnDefinition = "TEXT")
    private String encryptedFirstName;

    @Column(name = "email", nullable = false, columnDefinition = "TEXT")
    private String encryptedEmail;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public VerificationToken(
            UUID userId,
            String tokenHash,
            String encryptedFirstName,
            String encryptedEmail,
            Instant expiresAt
    ) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.encryptedFirstName = encryptedFirstName;
        this.encryptedEmail = encryptedEmail;
        this.expiresAt = expiresAt;
    }

    public void rotate(
            String tokenHash,
            String encryptedFirstName,
            String encryptedEmail,
            Instant expiresAt
    ) {
        this.tokenHash = tokenHash;
        this.encryptedFirstName = encryptedFirstName;
        this.encryptedEmail = encryptedEmail;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);

    }

}
