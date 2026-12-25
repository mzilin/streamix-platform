package com.mariuszilinskas.streamix.auth.identity.exception;

public class JwtTokenGenerationException extends RuntimeException {

    public JwtTokenGenerationException(String tokenType) {
        super(String.format("Error when generating %s.", tokenType));
    }

}
