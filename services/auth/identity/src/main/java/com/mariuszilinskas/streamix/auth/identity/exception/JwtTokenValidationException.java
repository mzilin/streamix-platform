package com.mariuszilinskas.streamix.auth.identity.exception;

public class JwtTokenValidationException extends RuntimeException {

    public JwtTokenValidationException() {
        super("Invalid JWT Token");
    }

}
