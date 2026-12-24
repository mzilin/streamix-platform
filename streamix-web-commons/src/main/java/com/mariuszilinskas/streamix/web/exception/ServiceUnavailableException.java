package com.mariuszilinskas.streamix.web.exception;

public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String serviceName) {
        this(serviceName, null);
    }

    public ServiceUnavailableException(String serviceName, Throwable cause) {
        super("%s service is currently unavailable".formatted(serviceName), cause);
    }

}
