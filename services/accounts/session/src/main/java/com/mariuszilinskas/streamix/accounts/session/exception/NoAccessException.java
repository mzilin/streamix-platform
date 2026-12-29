package com.mariuszilinskas.streamix.accounts.session.exception;

public class NoAccessException extends RuntimeException {

    public NoAccessException() {
        super("This request is forbidden");
    }

}
