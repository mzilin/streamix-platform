package com.mariuszilinskas.streamix.auth.session.exception;

public class CredentialsValidationException extends RuntimeException {

    public CredentialsValidationException() {
        super("Your email or password is incorrect");
    }

}
