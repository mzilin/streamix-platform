package com.mariuszilinskas.streamix.auth.identity.exception;

public class AccountServiceUnavailableException extends RuntimeException {

    public AccountServiceUnavailableException() {
        super("Account service is currently unavailable. Please try again later.");
    }

    public AccountServiceUnavailableException(Throwable cause) {
        super("Account service is currently unavailable. Please try again later.", cause);
    }

}
