package com.mariuszilinskas.streamix.users.account.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * This entity describes the user's addresses within the platform, including Billing and Shipping types.
 * Each address is automatically removed when the associated user account is deleted.
 *
 * @author Marius Zilinskas
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "addresses", schema = "streamix_account")
public class Address {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", updatable = false, nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "address_type", nullable = false)
    private AddressType addressType;

    @Column(name = "street_1", nullable = false, columnDefinition = "TEXT")
    private String encryptedStreet1;

    @Column(name = "street_2", columnDefinition = "TEXT")
    private String encryptedStreet2;

    @Column(name = "city", nullable = false, columnDefinition = "TEXT")
    private String encryptedCity;

    @Column(name = "county")
    private String county;

    @Column(nullable = false)
    private String country;

    @Column(name = "postcode", nullable = false, columnDefinition = "TEXT")
    private String encryptedPostcode;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Address(
            UUID addressId,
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
        this.id = addressId;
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

    public void updateAddress(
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
