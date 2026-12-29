package com.mariuszilinskas.streamix.accounts.user.dto;

import com.mariuszilinskas.streamix.accounts.user.model.UserAuthority;
import com.mariuszilinskas.streamix.accounts.user.model.UserRole;
import com.mariuszilinskas.streamix.accounts.user.model.UserStatus;

import java.util.Set;
import java.util.UUID;

public record AuthDetailsResponse(
        UUID userId,
        Set<UserRole> roles,
        Set<UserAuthority> authorities,
        UserStatus status
) {}
