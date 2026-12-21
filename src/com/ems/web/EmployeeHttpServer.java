package com.ems.web;

import com.ems.exception.DuplicateEmailException;
import com.ems.exception.EmployeeNotFoundException;
import com.ems.exception.InvalidEmployeeDataException;
import com.ems.model.Employee;
import com.ems.service.EmployeeService;
import com.ems.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Embedded HTTP server exposing the Employee Management System REST API and static web frontend.
 */
public class EmployeeHttpServer {
    private static final int MAX_BODY_BYTES = 1024 * 1024;
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            ".html", "text/html; charset=UTF-8",
            ".css", "text/css; charset=UTF-8",
            ".js", "application/javascript; charset=UTF-8",
            ".json", "application/json; charset=UTF-8",
            ".svg", "image/svg+xml",
            ".png", "image/png",
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".ico", "image/x-icon"
    );

    private final EmployeeService employeeService;
    private final Path webRoot;
    private final int port;
    private HttpServer server;

    public EmployeeHttpServer(EmployeeService employeeService, Path webRoot, int port) {
        this.employeeService = employeeService;
        this.webRoot = webRoot.toAbsolutePath().normalize();
        this.port = port;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.createContext("/api/employees", this::handleEmployeesApi);
        server.createContext("/api/health", this::handleHealth);
        server.createContext("/", this::handleStatic);
        server.start();
    }

    public int getPort() {
        return server == null ? port : server.getAddress().getPort();
    }

    public void stop(int delaySeconds) {
        if (server != null) {
            server.stop(delaySeconds);
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", "UP");
        payload.put("service", "Employee Management System");
        sendJson(exchange, 200, JsonUtil.toJsonValue(payload));
    }

    private void handleEmployeesApi(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        String method = exchange.getRequestMethod().toUpperCase();
        if ("OPTIONS".equals(method)) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String basePath = "/api/employees";
        String tail = path.length() > basePath.length() ? path.substring(basePath.length()) : "";
        if (tail.startsWith("/")) {
            tail = tail.substring(1);
        }

        try {
            if (tail.isEmpty()) {
                handleCollection(exchange, method);
            } else if ("stats".equals(tail) && "GET".equals(method)) {
                sendJson(exchange, 200, JsonUtil.toJsonValue(employeeService.getStats()));
            } else if (!tail.contains("/")) {
                String id = URLDecoder.decode(tail, StandardCharsets.UTF_8);
                handleItem(exchange, method, id);
            } else {
                sendError(exchange, 404, "Endpoint not found.");
            }
        } catch (EmployeeNotFoundException ex) {
            sendError(exchange, 404, ex.getMessage());
        } catch (DuplicateEmailException ex) {
            sendError(exchange, 409, ex.getMessage());
        } catch (InvalidEmployeeDataException | IllegalArgumentException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (Exception ex) {
            System.err.println("[EMS ERROR] " + ex.getMessage());
            sendError(exchange, 500, "Internal server error.");
        }
    }

    private void handleCollection(HttpExchange exchange, String method) throws IOException {
        switch (method) {
            case "GET" -> {
                Map<String, String> query = parseQueryParams(exchange.getRequestURI().getRawQuery());
                List<Employee> employees = employeeService.listEmployees(
                        query.get("search"),
                        query.get("department"),
                        query.get("status"),
                        query.get("sortBy"),
                        query.get("sortDir")
                );
                sendJson(exchange, 200, JsonUtil.employeesToJson(employees));
            }
            case "POST" -> {
                String body = readBody(exchange);
                Employee input = JsonUtil.mapToEmployee(JsonUtil.parseObject(body));
                Employee created = employeeService.registerEmployee(input);
                sendJson(exchange, 201, JsonUtil.employeeToJson(created));
            }
            default -> sendError(exchange, 405, "Method not allowed: " + method);
        }
    }

    private void handleItem(HttpExchange exchange, String method, String id) throws IOException {
        switch (method) {
            case "GET" -> {
                Employee employee = employeeService.getEmployeeById(id);
                sendJson(exchange, 200, JsonUtil.employeeToJson(employee));
            }
            case "PUT" -> {
                String body = readBody(exchange);
                Employee input = JsonUtil.mapToEmployee(JsonUtil.parseObject(body));
                Employee updated = employeeService.updateEmployee(id, input);
                sendJson(exchange, 200, JsonUtil.employeeToJson(updated));
            }
            case "DELETE" -> {
                employeeService.deleteEmployee(id);
                Map<String, Object> response = new LinkedHashMap<>();
                response.put("deleted", true);
                response.put("id", id);
                response.put("message", "Employee deleted successfully.");
                sendJson(exchange, 200, JsonUtil.toJsonValue(response));
            }
            default -> sendError(exchange, 405, "Method not allowed: " + method);
        }
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            sendError(exchange, 405, "Method not allowed.");
            return;
        }
        String rawPath = exchange.getRequestURI().getPath();
        if (rawPath == null || rawPath.isBlank() || "/".equals(rawPath)) {
            rawPath = "/index.html";
        }
        Path candidate = webRoot.resolve(rawPath.substring(1)).normalize();
        if (!candidate.startsWith(webRoot) || !Files.exists(candidate) || Files.isDirectory(candidate)) {
            if (!rawPath.contains(".")) {
                candidate = webRoot.resolve("index.html");
            }
        }
        if (!candidate.startsWith(webRoot) || !Files.exists(candidate) || Files.isDirectory(candidate)) {
            sendError(exchange, 404, "Resource not found.");
            return;
        }

        byte[] content = Files.readAllBytes(candidate);
        String contentType = resolveContentType(candidate.getFileName().toString());
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        if ("HEAD".equals(method)) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(content);
        }
    }

    private String resolveContentType(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot >= 0) {
            String ext = filename.substring(dot).toLowerCase();
            if (CONTENT_TYPES.containsKey(ext)) {
                return CONTENT_TYPES.get(ext);
            }
        }
        return "application/octet-stream";
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw new InvalidEmployeeDataException("Request body exceeds maximum allowed size.");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            if (pair.isBlank()) continue;
            int eq = pair.indexOf('=');
            if (eq >= 0) {
                String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            } else {
                String key = URLDecoder.decode(pair, StandardCharsets.UTF_8);
                params.put(key, "");
            }
        }
        return params;
    }

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("error", message);
        error.put("status", statusCode);
        sendJson(exchange, statusCode, JsonUtil.toJsonValue(error));
    }

    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
