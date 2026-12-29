package com.mariuszilinskas.streamix.accounts.session.exception;

public class JwtTokenValidationException extends RuntimeException {

    public JwtTokenValidationException() {
        super("Invalid JWT Token");
    }

}
