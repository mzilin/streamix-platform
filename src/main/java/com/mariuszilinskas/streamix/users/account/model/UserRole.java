package com.mariuszilinskas.streamix.users.account.model;

import lombok.Getter;

import java.util.Set;

/**
 * Defines the roles a user may hold, each carrying a fixed set of authorities.
 */
@Getter
public enum UserRole {

    USER(Set.of()),
    ADMIN(Set.of(UserAuthority.MANAGE_SETTINGS));

    private final Set<UserAuthority> authorities;

    UserRole(Set<UserAuthority> authorities) {
        this.authorities = authorities;
    }

}
