package com.mariuszilinskas.streamix.accounts.session.exception;

public class CredentialsValidationException extends RuntimeException {

    public CredentialsValidationException() {
        super("Your email or password is incorrect");
    }

}
