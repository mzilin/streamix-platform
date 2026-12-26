package com.mariuszilinskas.streamix.core.gateway.exception;

public class JwtTokenValidationException extends RuntimeException {

    public JwtTokenValidationException() {
        super("Invalid JWT Token");
    }

}
