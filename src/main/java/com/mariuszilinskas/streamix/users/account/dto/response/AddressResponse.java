package com.mariuszilinskas.streamix.users.account.dto.response;

import com.mariuszilinskas.streamix.users.account.model.AddressType;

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
