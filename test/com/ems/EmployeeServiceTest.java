package com.ems;

import com.ems.exception.DuplicateEmailException;
import com.ems.exception.EmployeeNotFoundException;
import com.ems.exception.InvalidEmployeeDataException;
import com.ems.model.Employee;
import com.ems.repository.FileEmployeeRepository;
import com.ems.service.EmployeeService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Dependency-free verification suite for EmployeeService and FileEmployeeRepository.
 */
public class EmployeeServiceTest {
    private static int passed = 0;

    public static void main(String[] args) throws IOException {
        Path tempDir = Files.createTempDirectory("ems-test-");
        Path dataFile = tempDir.resolve("employees.json");

        try {
            FileEmployeeRepository repo = new FileEmployeeRepository(dataFile, null);
            EmployeeService service = new EmployeeService(repo);

            testRegisterAndRetrieve(service);
            testDuplicateEmailRejected(service);
            testValidationErrors(service);
            testSearchFilterSortAndStats(service);
            testUpdateEmployee(service);
            testDeleteEmployee(service);
            testPersistenceAcrossReload(dataFile);

            System.out.println("ALL TESTS PASSED (" + passed + " assertions)");
        } finally {
            Files.deleteIfExists(dataFile);
            Files.deleteIfExists(tempDir);
        }
    }

    private static void testRegisterAndRetrieve(EmployeeService service) {
        Employee created = service.registerEmployee(new Employee(
                null, "Kiran Verma", "KIRAN.VERMA@company.com", "+91 9876500001",
                "Engineering", "Java Developer", 950000, "Active", "2025-01-10", "Hyderabad"
        ));
        assertEquals("EMP-1001", created.getId(), "first generated id");
        assertEquals("kiran.verma@company.com", created.getEmail(), "email normalized to lowercase");

        Employee fetched = service.getEmployeeById("EMP-1001");
        assertEquals("Kiran Verma", fetched.getFullName(), "fetched full name");
    }

    private static void testDuplicateEmailRejected(EmployeeService service) {
        assertThrows(DuplicateEmailException.class, () -> service.registerEmployee(new Employee(
                null, "Kiran Clone", "kiran.verma@company.com", "",
                "Engineering", "QA Engineer", 600000, "Active", "2025-02-01", "Pune"
        )), "duplicate email rejected");
    }

    private static void testValidationErrors(EmployeeService service) {
        assertThrows(InvalidEmployeeDataException.class, () -> service.registerEmployee(new Employee(
                null, "A", "invalid-email", "",
                "Engineering", "Dev", -100, "Active", "2025-01-01", "Remote"
        )), "invalid employee rejected");

        assertThrows(InvalidEmployeeDataException.class, () -> service.registerEmployee(new Employee(
                null, "Meera Joshi", "meera@company.com", "",
                "Product", "PM", 1200000, "UnknownStatus", "2025-01-01", "Bengaluru"
        )), "invalid status rejected");
    }

    private static void testSearchFilterSortAndStats(EmployeeService service) {
        service.registerEmployee(new Employee(
                null, "Deepika Rao", "deepika.rao@company.com", "+91 9876500002",
                "Design", "Product Designer", 1100000, "On Leave", "2024-09-01", "Bengaluru"
        ));
        service.registerEmployee(new Employee(
                null, "Arjun Menon", "arjun.menon@company.com", "+91 9876500003",
                "Engineering", "Tech Lead", 1800000, "Active", "2022-05-15", "Chennai"
        ));

        List<Employee> eng = service.listEmployees(null, "Engineering", null, "salary", "desc");
        assertEquals(2, eng.size(), "engineering department filter");
        assertEquals("Arjun Menon", eng.get(0).getFullName(), "sorted by salary desc");

        List<Employee> search = service.listEmployees("bengaluru", "All", "All", "id", "asc");
        assertEquals(1, search.size(), "search matches location");

        Map<String, Object> stats = service.getStats();
        assertEquals(3, stats.get("totalEmployees"), "stats total");
        assertEquals(2L, stats.get("activeEmployees"), "stats active");
        assertEquals(1L, stats.get("onLeaveEmployees"), "stats on leave");
        assertEquals(2, stats.get("departmentCount"), "stats departments");
    }

    private static void testUpdateEmployee(EmployeeService service) {
        Employee updated = service.updateEmployee("EMP-1001", new Employee(
                null, "Kiran Verma", "kiran.verma@company.com", "+91 9876500009",
                "Engineering", "Senior Java Developer", 1250000, "Active", "2025-01-10", "Hyderabad"
        ));
        assertEquals("Senior Java Developer", updated.getRole(), "updated role");
        assertEquals(1250000.0, updated.getSalary(), "updated salary");

        assertThrows(DuplicateEmailException.class, () -> service.updateEmployee("EMP-1001", new Employee(
                null, "Kiran Verma", "arjun.menon@company.com", "",
                "Engineering", "Senior Java Developer", 1250000, "Active", "2025-01-10", "Hyderabad"
        )), "update to another employee's email rejected");
    }

    private static void testDeleteEmployee(EmployeeService service) {
        service.deleteEmployee("EMP-1002");
        assertThrows(EmployeeNotFoundException.class, () -> service.getEmployeeById("EMP-1002"),
                "deleted employee not found");
        assertThrows(EmployeeNotFoundException.class, () -> service.deleteEmployee("EMP-9999"),
                "deleting missing employee throws");
    }

    private static void testPersistenceAcrossReload(Path dataFile) {
        FileEmployeeRepository reloaded = new FileEmployeeRepository(dataFile, null);
        EmployeeService reloadedService = new EmployeeService(reloaded);
        List<Employee> list = reloadedService.listEmployees(null, null, null, "id", "asc");
        assertEquals(2, list.size(), "persisted count after reload");
        assertEquals("EMP-1001", list.get(0).getId(), "first persisted id");
        assertEquals("Senior Java Developer", list.get(0).getRole(), "persisted role update");
    }

    private static void assertEquals(Object expected, Object actual, String label) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("FAILED [" + label + "]: expected=" + expected + ", actual=" + actual);
        }
        passed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String label) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                passed++;
                return;
            }
            throw new AssertionError("FAILED [" + label + "]: expected " + expectedType.getSimpleName()
                    + " but got " + ex.getClass().getSimpleName(), ex);
        }
        throw new AssertionError("FAILED [" + label + "]: expected " + expectedType.getSimpleName() + " to be thrown");
    }
}
