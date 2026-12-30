package com.mariuszilinskas.streamix.accounts.user.exception;

public class VerificationTokenValidationException extends RuntimeException {

    public VerificationTokenValidationException() {
        super("Invalid or expired verification token.");
    }

}
