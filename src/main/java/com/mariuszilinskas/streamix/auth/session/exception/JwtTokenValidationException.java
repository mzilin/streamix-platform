package com.mariuszilinskas.streamix.auth.session.exception;

public class JwtTokenValidationException extends RuntimeException {

    public JwtTokenValidationException() {
        super("Invalid JWT Token");
    }

}
