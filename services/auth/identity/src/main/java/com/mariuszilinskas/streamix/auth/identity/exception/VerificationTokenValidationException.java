package com.mariuszilinskas.streamix.auth.identity.exception;

public class VerificationTokenValidationException extends RuntimeException {

    public VerificationTokenValidationException() {
        super("Invalid or expired verification token.");
    }

}
