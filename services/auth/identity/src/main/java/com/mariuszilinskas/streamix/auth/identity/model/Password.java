package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Stores a user's hashed password together with brute-force protection state, including the failed-attempt counter and
 * a temporary lock expiry.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "passwords", schema = "streamix_identity")
public class Password {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "incorrect_entries", nullable = false)
    private int incorrectEntries;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    public Password(UUID userId, Instant createdAt) {
        this.userId = userId;
        this.updatedAt = createdAt;
    }

    public void updatePasswordHash(String passwordHash, Instant now) {
        this.passwordHash = passwordHash;
        resetFailedAttempts(now);
    }

    public void recordFailedAttempt(Instant now) {
        this.incorrectEntries++;
        this.updatedAt = now;
    }

    public void resetFailedAttempts(Instant now) {
        this.incorrectEntries = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
    }

    public void lockUntil(Instant lockedUntil, Instant now) {
        this.lockedUntil = lockedUntil;
        this.updatedAt = now;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public boolean hasExceededAttempts(int maxAttempts) {
        return incorrectEntries >= maxAttempts;
    }

}
