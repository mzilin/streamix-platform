package com.mariuszilinskas.streamix.accounts.user.exception;

/**
 * Thrown when a state transition is attempted on a user whose current status does not permit it.
 */
public class InvalidUserStateException extends RuntimeException {

    public InvalidUserStateException(String message) {
        super(message);
    }

}
