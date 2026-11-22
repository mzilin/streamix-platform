package com.mariuszilinskas.streamix.auth.identity.exception;

public class UserStatusAccessException extends RuntimeException {

    public UserStatusAccessException(String userStatus) {
        super(String.format("No Access as User Status is '%s'", userStatus));
    }

}
