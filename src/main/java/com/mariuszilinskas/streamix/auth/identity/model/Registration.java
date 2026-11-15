package com.mariuszilinskas.streamix.auth.identity.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "registrations", schema = "streamix_identity")
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "registration_id", nullable = false, unique = true, updatable = false)
    private UUID registrationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "first_name", columnDefinition = "TEXT")
    private String encryptedFirstName;

    @Column(name = "last_name", columnDefinition = "TEXT")
    private String encryptedLastName;

    @Column(name = "email", columnDefinition = "TEXT")
    private String encryptedEmail;

    @Column(name = "email_hash", nullable = false)
    private String emailHash;

    @Column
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
            Instant expiresAt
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
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void markAccountCreated(UUID userId) {
        this.userId = userId;
        this.state = RegistrationState.ACCOUNT_CREATED;
        this.updatedAt = Instant.now();
    }

    public void markDuplicateIgnored() {
        this.state = RegistrationState.DUPLICATE_IGNORED;
        this.passwordHash = null;
        this.encryptedFirstName = null;
        this.encryptedLastName = null;
        this.country = null;
        this.updatedAt = Instant.now();
    }

    public void markVerificationPending() {
        this.state = RegistrationState.VERIFICATION_PENDING;
        this.passwordHash = null;
        this.encryptedFirstName = null;
        this.encryptedLastName = null;
        this.country = null;
        this.updatedAt = Instant.now();
    }

    public void markFailed(String error) {
        this.state = RegistrationState.FAILED_REQUIRES_RECONCILIATION;
        this.updatedAt = Instant.now();
    }

}
