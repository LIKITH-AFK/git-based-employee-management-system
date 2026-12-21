package com.ems;

import com.ems.repository.EmployeeRepository;
import com.ems.repository.FileEmployeeRepository;
import com.ems.service.EmployeeService;
import com.ems.web.EmployeeHttpServer;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Entry point for the Employee Management System web server.
 */
public class App {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws IOException {
        int port = parsePort(args);
        Path dataFile = Path.of("data", "employees.json");
        Path seedFile = Path.of("data", "employees.seed.json");
        Path webRoot = Path.of("web");

        EmployeeRepository repository = new FileEmployeeRepository(dataFile, seedFile);
        EmployeeService service = new EmployeeService(repository);
        EmployeeHttpServer server = new EmployeeHttpServer(service, webRoot, port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down Employee Management System...");
            server.stop(1);
        }));

        server.start();
        System.out.println("====================================================");
        System.out.println(" Employee Management System is running!");
        System.out.println(" Web UI   : http://localhost:" + server.getPort());
        System.out.println(" REST API : http://localhost:" + server.getPort() + "/api/employees");
        System.out.println(" Data file: " + dataFile.toAbsolutePath());
        System.out.println(" Press Ctrl+C to stop.");
        System.out.println("====================================================");
    }

    private static int parsePort(String[] args) {
        for (int i = 0; i < args.length; i++) {
            if (("--port".equals(args[i]) || "-p".equals(args[i])) && i + 1 < args.length) {
                try {
                    int parsed = Integer.parseInt(args[i + 1]);
                    if (parsed > 0 && parsed <= 65535) {
                        return parsed;
                    }
                } catch (NumberFormatException ignored) {
                    System.err.println("Invalid port '" + args[i + 1] + "', using default " + DEFAULT_PORT);
                }
            }
        }
        return DEFAULT_PORT;
    }
}
