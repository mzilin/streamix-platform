package com.mariuszilinskas.streamix.accounts.session.exception;

public class JwtTokenGenerationException extends RuntimeException {

    public JwtTokenGenerationException(String tokenType) {
        super(String.format("Error when generating %s.", tokenType));
    }

}
