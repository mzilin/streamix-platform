package com.mariuszilinskas.streamix.auth.identity.model;

public enum UserStatus {

    PENDING,
    ACTIVE,
    INACTIVE,
    LOCKED,
    SUSPENDED;

    public static boolean blocksCredentialAccess(UserStatus status) {
        return status == INACTIVE || status == LOCKED || status == SUSPENDED;
    }

}
