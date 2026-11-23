package com.mariuszilinskas.streamix.users.account.dto;

import com.mariuszilinskas.streamix.users.account.model.UserAuthority;
import com.mariuszilinskas.streamix.users.account.model.UserRole;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserAdminResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String country,
        boolean isEmailVerified,
        String status,
        Set<UserRole> roles,
        Set<UserAuthority> authorities,
        Instant createdAt
) {}
