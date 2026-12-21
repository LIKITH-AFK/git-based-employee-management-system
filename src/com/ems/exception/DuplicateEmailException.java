package com.ems.exception;

/**
 * Thrown when attempting to register or update an employee with an existing email address.
 */
public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String message) {
        super(message);
    }
}
