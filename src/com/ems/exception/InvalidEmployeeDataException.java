package com.ems.exception;

/**
 * Thrown when supplied employee data fails business or format validation.
 */
public class InvalidEmployeeDataException extends RuntimeException {
    public InvalidEmployeeDataException(String message) {
        super(message);
    }
}
