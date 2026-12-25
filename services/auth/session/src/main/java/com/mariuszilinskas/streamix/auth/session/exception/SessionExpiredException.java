package com.mariuszilinskas.streamix.auth.session.exception;

public class SessionExpiredException extends RuntimeException {

    public SessionExpiredException() {
        super("Session expired");
    }

}
