package com.ems.exception;

/**
 * Thrown when an employee record cannot be found by ID.
 */
public class EmployeeNotFoundException extends RuntimeException {
    public EmployeeNotFoundException(String message) {
        super(message);
    }
}
