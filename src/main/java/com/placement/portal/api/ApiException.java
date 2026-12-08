package com.placement.portal.api;

import org.springframework.http.HttpStatus;

// Thrown by the API layer; ApiExceptionHandler turns it into a JSON problem response
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException notFound(String what) {
        return new ApiException(HttpStatus.NOT_FOUND, what + " not found");
    }
}
