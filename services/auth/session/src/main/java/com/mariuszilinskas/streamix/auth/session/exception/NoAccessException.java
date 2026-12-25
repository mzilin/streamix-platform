package com.mariuszilinskas.streamix.auth.session.exception;

public class NoAccessException extends RuntimeException {

    public NoAccessException() {
        super("This request is forbidden");
    }

}
