package com.mariuszilinskas.streamix.accounts.profile.exception;

public class IncorrectFileException extends RuntimeException {

    public IncorrectFileException(String extension) {
        super("Incorrect file extension: " + extension);
    }

}
