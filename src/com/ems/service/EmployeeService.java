package com.ems.service;

import com.ems.exception.DuplicateEmailException;
import com.ems.exception.EmployeeNotFoundException;
import com.ems.exception.InvalidEmployeeDataException;
import com.ems.model.Employee;
import com.ems.repository.EmployeeRepository;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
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

    /**
     * Lists employees with optional search, department filter, status filter, and sorting.
     */
    public List<Employee> listEmployees(String search, String department, String status,
                                        String sortBy, String sortDir) {
        String query = safeTrim(search).toLowerCase(Locale.ROOT);
        String deptFilter = safeTrim(department);
        String statusFilter = safeTrim(status);

        Comparator<Employee> comparator = buildComparator(safeTrim(sortBy));
        if ("desc".equalsIgnoreCase(safeTrim(sortDir))) {
            comparator = comparator.reversed();
        }

        return repository.findAll().stream()
                .filter(e -> matchesSearch(e, query))
                .filter(e -> deptFilter.isEmpty() || deptFilter.equalsIgnoreCase("All")
                        || e.getDepartment().equalsIgnoreCase(deptFilter))
                .filter(e -> statusFilter.isEmpty() || statusFilter.equalsIgnoreCase("All")
                        || e.getStatus().equalsIgnoreCase(statusFilter))
                .sorted(comparator)
                .toList();
    }

    /**
     * Returns a single employee by ID or throws EmployeeNotFoundException.
     */
    public Employee getEmployeeById(String id) {
        return repository.findById(safeTrim(id))
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with ID: " + id));
    }

    /**
     * Updates an existing employee record while preserving ID and enforcing unique email.
     */
    public Employee updateEmployee(String id, Employee input) {
        String cleanId = safeTrim(id);
        repository.findById(cleanId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with ID: " + cleanId));

        Employee updated = normalizeAndValidate(input, cleanId);
        repository.findByEmail(updated.getEmail()).ifPresent(existing -> {
            if (!existing.getId().equals(cleanId)) {
                throw new DuplicateEmailException(
                        "Another employee is already using email '" + updated.getEmail() + "'.");
            }
        });
        return repository.save(updated);
    }

    /**
     * Deletes an employee record by ID or throws EmployeeNotFoundException if absent.
     */
    public void deleteEmployee(String id) {
        String cleanId = safeTrim(id);
        boolean deleted = repository.deleteById(cleanId);
        if (!deleted) {
            throw new EmployeeNotFoundException("Employee not found with ID: " + cleanId);
        }
    }

    /**
     * Computes summary statistics across all registered employees.
     */
    public Map<String, Object> getStats() {
        List<Employee> all = repository.findAll();
        long activeCount = 0;
        long onLeaveCount = 0;
        long inactiveCount = 0;
        double totalSalary = 0.0;
        Map<String, Integer> departmentCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Employee e : all) {
            switch (e.getStatus()) {
                case "Active" -> activeCount++;
                case "On Leave" -> onLeaveCount++;
                case "Inactive" -> inactiveCount++;
                default -> { }
            }
            totalSalary += e.getSalary();
            departmentCounts.merge(e.getDepartment(), 1, Integer::sum);
        }

        double averageSalary = all.isEmpty() ? 0.0 : Math.round((totalSalary / all.size()) * 100.0) / 100.0;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalEmployees", all.size());
        stats.put("activeEmployees", activeCount);
        stats.put("onLeaveEmployees", onLeaveCount);
        stats.put("inactiveEmployees", inactiveCount);
        stats.put("departmentCount", departmentCounts.size());
        stats.put("averageSalary", averageSalary);
        stats.put("totalPayroll", Math.round(totalSalary * 100.0) / 100.0);
        stats.put("departmentCounts", departmentCounts);
        return stats;
    }

    private boolean matchesSearch(Employee e, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return containsIgnoreCase(e.getId(), query)
                || containsIgnoreCase(e.getFullName(), query)
                || containsIgnoreCase(e.getEmail(), query)
                || containsIgnoreCase(e.getDepartment(), query)
                || containsIgnoreCase(e.getRole(), query)
                || containsIgnoreCase(e.getLocation(), query);
    }

    private boolean containsIgnoreCase(String value, String lowercaseQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowercaseQuery);
    }

    private Comparator<Employee> buildComparator(String sortBy) {
        return switch (sortBy.toLowerCase(Locale.ROOT)) {
            case "name", "fullname" -> Comparator.comparing(Employee::getFullName, String.CASE_INSENSITIVE_ORDER);
            case "department" -> Comparator.comparing(Employee::getDepartment, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Employee::getFullName, String.CASE_INSENSITIVE_ORDER);
            case "salary" -> Comparator.comparingDouble(Employee::getSalary);
            case "joindate" -> Comparator.comparing(Employee::getJoinDate, String.CASE_INSENSITIVE_ORDER);
            case "status" -> Comparator.comparing(Employee::getStatus, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Employee::getId, String.CASE_INSENSITIVE_ORDER);
        };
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
