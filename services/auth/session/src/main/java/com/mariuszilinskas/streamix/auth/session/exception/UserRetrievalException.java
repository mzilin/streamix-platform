package com.mariuszilinskas.streamix.auth.session.exception;

public class UserRetrievalException extends RuntimeException {

    public UserRetrievalException() {
        super("Failed to retrieve user information. Try again later.");
    }

}
