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
public abstract class AbstractCredential {

    @Column(name = "incorrect_entries", nullable = false)
    private int incorrectEntries;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated = Instant.now();

    @Version
    private long version;

    public void recordFailedAttempt() {
        incorrectEntries++;
        lastUpdated = Instant.now();
    }

    public void resetFailedAttempts() {
        incorrectEntries = 0;
        lockedUntil = null;
        lastUpdated = Instant.now();
    }

    public void lockUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
        lastUpdated = Instant.now();
    }

    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(Instant.now());
    }
}
