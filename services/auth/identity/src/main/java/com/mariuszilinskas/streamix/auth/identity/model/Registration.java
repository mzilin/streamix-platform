
package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Tracks user registration state and encrypted personal data through email verification or failure. Clears sensitive
 * fields when no longer needed.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "registrations", schema = "streamix_identity")
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "registration_id", nullable = false, unique = true, updatable = false)
    private UUID registrationId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "encrypted_first_name")
    private String encryptedFirstName;

    @Column(name = "encrypted_last_name")
    private String encryptedLastName;

    @Column(name = "encrypted_email", nullable = false)
    private String encryptedEmail;

    @Column(name = "email_hash", nullable = false)
    private String emailHash;

    @Column(nullable = false)
    private String country;

    @Column(name = "password_hash")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationState state;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public Registration(
            UUID registrationId,
            String encryptedFirstName,
            String encryptedLastName,
            String encryptedEmail,
            String emailHash,
            String country,
            String passwordHash,
            Instant expiresAt,
            Instant now
    ) {
        this.registrationId = registrationId;
        this.encryptedFirstName = encryptedFirstName;
        this.encryptedLastName = encryptedLastName;
        this.encryptedEmail = encryptedEmail;
        this.emailHash = emailHash;
        this.country = country;
        this.passwordHash = passwordHash;
        this.expiresAt = expiresAt;
        this.state = RegistrationState.INITIATED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void markAccountCreated(UUID userId, Instant now) {
        this.userId = userId;
        this.state = RegistrationState.ACCOUNT_CREATED;
        this.updatedAt = now;
    }

    public void markDuplicateIgnored(Instant now) {
        this.state = RegistrationState.DUPLICATE_IGNORED;
        clearSensitiveRegistrationData();
        this.updatedAt = now;
    }

    public void markVerificationPending(Instant now) {
        this.state = RegistrationState.VERIFICATION_PENDING;
        clearSensitiveRegistrationData();
        this.updatedAt = now;
    }

    public void markVerified(Instant now) {
        this.state = RegistrationState.VERIFIED;
        this.updatedAt = now;
    }

    public void markFailed(Instant now) {
        this.state = RegistrationState.FAILED_REQUIRES_RECONCILIATION;
        this.updatedAt = now;
    }

    private void clearSensitiveRegistrationData() {
        this.passwordHash = null;
        this.encryptedFirstName = null;
        this.encryptedLastName = null;
    }

}
