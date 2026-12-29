package com.mariuszilinskas.streamix.accounts.session.exception;

public class RefreshTokenValidationException extends RuntimeException {

    public RefreshTokenValidationException(String message) {
        super(message);
    }

}
