package com.mariuszilinskas.streamix.users.account.model;

import com.mariuszilinskas.streamix.users.account.converter.UserRoleConverter;
import com.mariuszilinskas.streamix.users.account.exception.InvalidUserStateException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * This entity describes a User within the platform. It stores personal and account-related information.
 * It also handles relationships with other entities, such as user profiles and addresses.
 *
 * @author Marius Zilinskas
 */

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "users", schema = "streamix_account")
public class User {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "registration_id", updatable = false, nullable = false)
    private UUID registrationId;

    @Column(name = "first_name", nullable = false, columnDefinition = "TEXT")
    private String encryptedFirstName;

    @Column(name = "last_name", nullable = false, columnDefinition = "TEXT")
    private String encryptedLastName;

    @Column(name = "email", nullable = false, columnDefinition = "TEXT")
    private String encryptedEmail;

    @Column(name = "email_hash", nullable = false, unique = true)
    private String emailHash;

    @Column(nullable = false)
    private String country;

    @Column(name = "is_email_verified", nullable = false)
    private boolean isEmailVerified = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    @Convert(converter = UserRoleConverter.class)
    @Column(name = "roles", nullable = false)
    private Set<UserRole> roles;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public User(
            UUID userId,
            UUID registrationId,
            String firstName,
            String lastName,
            String email,
            String emailHash,
            String country,
            Instant now
    ) {
        this.id = userId;
        this.registrationId = registrationId;

        this.encryptedFirstName = firstName;
        this.encryptedLastName = lastName;
        this.encryptedEmail = email;
        this.emailHash = emailHash;
        this.country = country;

        this.isEmailVerified = false;
        this.status = UserStatus.PENDING;
        this.roles = Set.of(UserRole.USER);

        this.createdAt = now;
        this.updatedAt = now;
    }

    @Transient
    public Set<UserAuthority> getAuthorities() {
        if (roles == null || roles.isEmpty()) {
            return Set.of();
        }

        return roles.stream()
                .flatMap(role -> role.getAuthorities().stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    public void updatePersonalDetails(
            String firstName,
            String lastName,
            String country,
            Instant now
    ) {
        this.encryptedFirstName = firstName;
        this.encryptedLastName = lastName;
        this.country = country;
        this.updatedAt = now;
    }

    public void changeEmail(String encryptedEmail, String emailHash, Instant now) {
        if (this.emailHash.equals(emailHash)) {
            return;
        }

        this.encryptedEmail = encryptedEmail;
        this.emailHash = emailHash;
        this.isEmailVerified = false;

        if (this.status == UserStatus.ACTIVE) {
            this.status = UserStatus.PENDING;
        }

        this.updatedAt = now;
    }

    public void verifyEmail(Instant now) {
        if (this.isEmailVerified) {
            return;
        }

        this.isEmailVerified = true;

        if (this.status == UserStatus.PENDING) {
            this.status = UserStatus.ACTIVE;
        }

        this.updatedAt = now;
    }

    public void suspendUser(Instant now) {
        if (this.status == UserStatus.SUSPENDED) {
            return;
        }

        this.status = UserStatus.SUSPENDED;
        this.updatedAt = now;
    }

    public void activateUser(Instant now) {
        if (this.status == UserStatus.ACTIVE) {
            return;
        }

        if (!this.isEmailVerified) {
            throw new InvalidUserStateException("Cannot activate an unverified user");
        }

        if (this.status != UserStatus.SUSPENDED && this.status != UserStatus.INACTIVE) {
            throw new InvalidUserStateException("User cannot be activated from status: " + this.status);
        }

        this.status = UserStatus.ACTIVE;
        this.updatedAt = now;
    }

}
