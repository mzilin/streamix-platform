package com.mariuszilinskas.streamix.accounts.session.exception;

public class SessionExpiredException extends RuntimeException {

    public SessionExpiredException() {
        super("Session expired");
    }

}
