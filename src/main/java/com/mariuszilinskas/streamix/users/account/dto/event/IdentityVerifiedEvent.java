package com.mariuszilinskas.streamix.users.account.dto.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IdentityVerifiedEvent(
        UUID eventId,
        String eventVersion,
        Instant occurredAt,
        UUID userId,
        String email
) {}
