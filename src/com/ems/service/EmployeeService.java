package com.ems.service;

import com.ems.exception.DuplicateEmailException;
import com.ems.exception.InvalidEmployeeDataException;
import com.ems.model.Employee;
import com.ems.repository.EmployeeRepository;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Business logic layer for employee management operations.
 */
public class EmployeeService {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+]?[0-9\\s-]{7,20}$");
    private static final Set<String> VALID_STATUSES =
            Set.of("Active", "On Leave", "Inactive");

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    /**
     * Registers a new employee after validating input fields and checking email uniqueness.
     */
    public Employee registerEmployee(Employee input) {
        Employee candidate = normalizeAndValidate(input, null);
        if (repository.findByEmail(candidate.getEmail()).isPresent()) {
            throw new DuplicateEmailException(
                    "An employee with email '" + candidate.getEmail() + "' is already registered.");
        }
        candidate.setId(repository.nextId());
        return repository.save(candidate);
    }

    EmployeeRepository getRepository() {
        return repository;
    }

    Employee normalizeAndValidate(Employee input, String existingId) {
        if (input == null) {
            throw new InvalidEmployeeDataException("Employee payload is required.");
        }

        String fullName = safeTrim(input.getFullName());
        String email = safeTrim(input.getEmail()).toLowerCase();
        String phone = safeTrim(input.getPhone());
        String department = safeTrim(input.getDepartment());
        String role = safeTrim(input.getRole());
        String status = safeTrim(input.getStatus());
        String joinDate = safeTrim(input.getJoinDate());
        String location = safeTrim(input.getLocation());
        double salary = input.getSalary();

        if (fullName.length() < 2 || fullName.length() > 100) {
            throw new InvalidEmployeeDataException("Full name must be between 2 and 100 characters.");
        }
        if (email.isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmployeeDataException("Please provide a valid email address.");
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new InvalidEmployeeDataException("Phone number format is invalid.");
        }
        if (department.isEmpty()) {
            throw new InvalidEmployeeDataException("Department is required.");
        }
        if (role.isEmpty()) {
            throw new InvalidEmployeeDataException("Role / Job title is required.");
        }
        if (Double.isNaN(salary) || Double.isInfinite(salary) || salary < 0) {
            throw new InvalidEmployeeDataException("Salary must be a non-negative number.");
        }
        if (status.isEmpty()) {
            status = "Active";
        }
        if (!VALID_STATUSES.contains(status)) {
            throw new InvalidEmployeeDataException(
                    "Status must be one of: Active, On Leave, Inactive.");
        }
        if (joinDate.isEmpty()) {
            joinDate = LocalDate.now().toString();
        } else {
            try {
                LocalDate.parse(joinDate);
            } catch (DateTimeParseException ex) {
                throw new InvalidEmployeeDataException("Join date must follow YYYY-MM-DD format.");
            }
        }
        if (location.isEmpty()) {
            location = "Remote";
        }

        return new Employee(existingId, fullName, email, phone, department, role, salary, status, joinDate, location);
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
