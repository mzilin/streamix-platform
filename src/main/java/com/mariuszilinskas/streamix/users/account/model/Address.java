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

    @Column(name = "street_1", nullable = false)
    private String street1;

    @Column(name = "street_2")
    private String street2;

    @Column(nullable = false)
    private String city;

    @Column
    private String county;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private String postcode;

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
            String street1,
            String street2,
            String city,
            String county,
            String country,
            String postcode,
            Instant now
    ) {
        this.id = addressId;
        this.userId = userId;
        this.addressType = addressType;

        this.street1 = street1;
        this.street2 = street2;
        this.city = city;
        this.county = county;
        this.country = country;
        this.postcode = postcode;

        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateAddress(
            AddressType addressType,
            String street1,
            String street2,
            String city,
            String county,
            String country,
            String postcode,
            Instant now
    ) {
        this.addressType = addressType;
        this.street1 = street1;
        this.street2 = street2;
        this.city = city;
        this.county = county;
        this.country = country;
        this.postcode = postcode;
        this.updatedAt = now;
    }

}
