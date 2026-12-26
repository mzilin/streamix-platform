package com.mariuszilinskas.streamix.accounts.user.model;

import lombok.Getter;

import java.util.Set;

@Getter
public enum UserRole {

    USER(Set.of()),
    ADMIN(Set.of(UserAuthority.MANAGE_SETTINGS));

    private final Set<UserAuthority> authorities;

    UserRole(Set<UserAuthority> authorities) {
        this.authorities = authorities;
    }

}
