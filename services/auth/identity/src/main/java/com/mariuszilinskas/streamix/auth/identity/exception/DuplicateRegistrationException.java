package com.mariuszilinskas.streamix.auth.identity.exception;

public class DuplicateRegistrationException extends RuntimeException {

    public DuplicateRegistrationException() {
        super("Duplicate registration detected.");
    }

}
