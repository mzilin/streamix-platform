package com.mariuszilinskas.streamix.accounts.user.exception;

public class ResetTokenValidationException extends RuntimeException {

    public ResetTokenValidationException() {
        super("Reset Token doesn't exist or has expired.");
    }

}
