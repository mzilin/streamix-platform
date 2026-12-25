package com.mariuszilinskas.streamix.users.account.exception;

/**
 * Thrown when a registration attempt conflicts with an existing user's email under a different registration operation.
 */
public class RegistrationConflictException extends RuntimeException {

    public RegistrationConflictException() {
        super("A user with this email already exists under a different registration operation.");
    }

}
