package com.mariuszilinskas.streamix.accounts.session.dto;

import com.mariuszilinskas.streamix.accounts.session.model.UserAuthority;
import com.mariuszilinskas.streamix.accounts.session.model.UserRole;
import com.mariuszilinskas.streamix.accounts.session.model.UserStatus;

import java.util.List;
import java.util.UUID;

public record AuthDetails(
    UUID userId,
    List<UserRole> roles,
    List<UserAuthority> authorities,
    UserStatus status
) {}
