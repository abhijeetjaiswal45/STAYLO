package com.staylo.exception;

/**
 * Thrown when an outbound Google Maps Platform API call fails or is misconfigured.
 */
public class ExternalApiException extends RuntimeException {
    public ExternalApiException(String message) {
        super(message);
    }

    public ExternalApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
