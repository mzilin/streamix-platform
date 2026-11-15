package com.mariuszilinskas.streamix.users.account.dto;

import com.mariuszilinskas.streamix.users.account.model.UserAuthority;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
import com.mariuszilinskas.streamix.users.account.model.UserStatus;

import java.util.Set;
import java.util.UUID;

public record AuthDetailsResponse(
        UUID userId,
        Set<UserRole> roles,
        Set<UserAuthority> authorities,
        UserStatus status
) {}
