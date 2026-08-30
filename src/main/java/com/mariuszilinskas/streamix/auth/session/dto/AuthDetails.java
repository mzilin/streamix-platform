package com.mariuszilinskas.streamix.auth.session.dto;

import com.mariuszilinskas.streamix.auth.session.enums.UserAuthority;
import com.mariuszilinskas.streamix.auth.session.enums.UserRole;
import com.mariuszilinskas.streamix.auth.session.enums.UserStatus;

import java.util.List;
import java.util.UUID;

public record AuthDetails(
        UUID userId,
        List<UserRole> roles,
        List<UserAuthority> authorities,
        UserStatus status
) {}
