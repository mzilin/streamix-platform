package com.mariuszilinskas.streamix.accounts.user.exception;

public class PasswordValidationException extends RuntimeException {

    public PasswordValidationException() {
        super("Password validation failed");
    }

}
