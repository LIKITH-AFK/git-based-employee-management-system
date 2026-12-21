package com.ems.repository;

import com.ems.model.Employee;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for employee records.
 */
public interface EmployeeRepository {
    List<Employee> findAll();

    Optional<Employee> findById(String id);

    Optional<Employee> findByEmail(String email);

    Employee save(Employee employee);

    boolean deleteById(String id);

    String nextId();
}
