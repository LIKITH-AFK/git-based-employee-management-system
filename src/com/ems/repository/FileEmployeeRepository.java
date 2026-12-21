package com.ems.repository;

import com.ems.model.Employee;
import com.ems.util.JsonUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * File-backed EmployeeRepository implementation using LinkedHashMap/ArrayList collections
 * and atomic JSON file persistence.
 */
public class FileEmployeeRepository implements EmployeeRepository {
    private final Path dataFile;
    private final Path seedFile;
    private final Map<String, Employee> employeesById = new LinkedHashMap<>();
    private int sequence = 1000;

    public FileEmployeeRepository(Path dataFile, Path seedFile) {
        this.dataFile = dataFile;
        this.seedFile = seedFile;
        load();
    }

    @Override
    public synchronized List<Employee> findAll() {
        List<Employee> result = new ArrayList<>(employeesById.size());
        for (Employee e : employeesById.values()) {
            result.add(e.copy());
        }
        return result;
    }

    @Override
    public synchronized Optional<Employee> findById(String id) {
        Employee found = employeesById.get(id);
        return found == null ? Optional.empty() : Optional.of(found.copy());
    }

    @Override
    public synchronized Optional<Employee> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String normalized = email.trim().toLowerCase();
        for (Employee e : employeesById.values()) {
            if (e.getEmail() != null && e.getEmail().trim().toLowerCase().equals(normalized)) {
                return Optional.of(e.copy());
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized Employee save(Employee employee) {
        Employee copy = employee.copy();
        employeesById.put(copy.getId(), copy);
        advanceSequence(copy.getId());
        persist();
        return copy.copy();
    }

    @Override
    public synchronized boolean deleteById(String id) {
        Employee removed = employeesById.remove(id);
        if (removed != null) {
            persist();
            return true;
        }
        return false;
    }

    @Override
    public synchronized String nextId() {
        sequence++;
        while (employeesById.containsKey("EMP-" + sequence)) {
            sequence++;
        }
        return "EMP-" + sequence;
    }

    private void load() {
        try {
            if (dataFile.getParent() != null) {
                Files.createDirectories(dataFile.getParent());
            }
            if (!Files.exists(dataFile) && seedFile != null && Files.exists(seedFile)) {
                Files.copy(seedFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
            if (!Files.exists(dataFile)) {
                persist();
                return;
            }
            String content = Files.readString(dataFile, StandardCharsets.UTF_8).trim();
            if (content.isEmpty()) {
                return;
            }
            List<Map<String, Object>> records = JsonUtil.parseObjectArray(content);
            for (Map<String, Object> record : records) {
                Employee e = JsonUtil.mapToEmployee(record);
                if (e.getId() != null && !e.getId().isBlank()) {
                    employeesById.put(e.getId(), e);
                    advanceSequence(e.getId());
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load employee data from " + dataFile, ex);
        }
    }

    private void persist() {
        try {
            if (dataFile.getParent() != null) {
                Files.createDirectories(dataFile.getParent());
            }
            Path tempFile = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
            String json = JsonUtil.employeesToJson(new ArrayList<>(employeesById.values())) + System.lineSeparator();
            Files.writeString(tempFile, json, StandardCharsets.UTF_8);
            try {
                Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFallback) {
                Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist employee data to " + dataFile, ex);
        }
    }

    private void advanceSequence(String id) {
        if (id != null && id.startsWith("EMP-")) {
            try {
                int num = Integer.parseInt(id.substring(4));
                if (num > sequence) {
                    sequence = num;
                }
            } catch (NumberFormatException ignored) {
                // Non-numeric IDs do not affect auto-sequence
            }
        }
    }
}
