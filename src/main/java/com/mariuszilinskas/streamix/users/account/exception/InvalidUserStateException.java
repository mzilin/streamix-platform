package com.mariuszilinskas.streamix.users.account.exception;

/**
 * Thrown when a state transition is attempted on a user whose current status does not permit it.
 */
public class InvalidUserStateException extends RuntimeException {

    public InvalidUserStateException(String message) {
        super(message);
    }
}
