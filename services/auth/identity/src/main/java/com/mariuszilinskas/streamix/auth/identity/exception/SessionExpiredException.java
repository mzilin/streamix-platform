package com.mariuszilinskas.streamix.auth.identity.exception;

public class SessionExpiredException extends RuntimeException {

    public SessionExpiredException() {
        super("Session expired");
    }

}
