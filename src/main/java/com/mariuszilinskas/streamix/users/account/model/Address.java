
package com.mariuszilinskas.streamix.users.account.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a postal address belonging to a user, with PII fields stored encrypted.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "addresses", schema = "streamix_account")
public class Address {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "address_type", nullable = false)
    private AddressType addressType;

    @Column(name = "encrypted_street_1", nullable = false)
    private String encryptedStreet1;

    @Column(name = "encrypted_street_2")
    private String encryptedStreet2;

    @Column(name = "encrypted_city", nullable = false)
    private String encryptedCity;

    @Column(name = "county")
    private String county;

    @Column(name = "country", nullable = false)
    private String country;

    @Column(name = "encrypted_postcode", nullable = false)
    private String encryptedPostcode;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Address(
            UUID id,
            UUID userId,
            AddressType addressType,
            String encryptedStreet1,
            String encryptedStreet2,
            String encryptedCity,
            String county,
            String country,
            String encryptedPostcode,
            Instant now
    ) {
        this.id = id;
        this.userId = userId;
        this.addressType = addressType;
        this.encryptedStreet1 = encryptedStreet1;
        this.encryptedStreet2 = encryptedStreet2;
        this.encryptedCity = encryptedCity;
        this.county = county;
        this.country = country;
        this.encryptedPostcode = encryptedPostcode;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            AddressType addressType,
            String encryptedStreet1,
            String encryptedStreet2,
            String encryptedCity,
            String county,
            String country,
            String encryptedPostcode,
            Instant now
    ) {
        this.addressType = addressType;
        this.encryptedStreet1 = encryptedStreet1;
        this.encryptedStreet2 = encryptedStreet2;
        this.encryptedCity = encryptedCity;
        this.county = county;
        this.country = country;
        this.encryptedPostcode = encryptedPostcode;
        this.updatedAt = now;
    }

}
