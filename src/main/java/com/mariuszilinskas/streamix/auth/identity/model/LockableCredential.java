package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@MappedSuperclass
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class LockableCredential {

    @Column(name = "incorrect_entries", nullable = false)
    private int incorrectEntries;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected LockableCredential(Instant createdAt) {
        this.updatedAt = createdAt;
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
