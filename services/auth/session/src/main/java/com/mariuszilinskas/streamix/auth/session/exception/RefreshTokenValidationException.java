package com.mariuszilinskas.streamix.auth.session.exception;

public class RefreshTokenValidationException extends RuntimeException {

    public RefreshTokenValidationException(String message) {
        super(message);
    }

}
