package com.mariuszilinskas.streamix.accounts.user.dto.response;

import com.mariuszilinskas.streamix.accounts.user.model.AddressType;

import java.time.Instant;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        UUID userId,
        AddressType addressType,
        String street1,
        String street2,
        String city,
        String county,
        String country,
        String postcode,
        Instant createdAt,
        Instant updatedAt
) {}
