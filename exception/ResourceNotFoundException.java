package com.staylo.exception;

/**
 * Thrown when a requested domain resource or Google Place ID cannot be found.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
