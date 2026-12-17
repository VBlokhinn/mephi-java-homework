package ru.mephi.finance.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import ru.mephi.finance.model.Operation;
import ru.mephi.finance.model.User;
import ru.mephi.finance.model.Wallet;
import ru.mephi.finance.service.AuthService;
import ru.mephi.finance.service.FinanceService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FinanceHttpServer {
    private final AuthService authService;
    private final FinanceService financeService;
    private final ObjectMapper objectMapper;
    private final HttpServer server;
    private final ExecutorService executor;

    public FinanceHttpServer(AuthService authService, FinanceService financeService, int port) throws IOException {
        this.authService = Objects.requireNonNull(authService, "authService cannot be null");
        this.financeService = Objects.requireNonNull(financeService, "financeService cannot be null");

        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.executor = Executors.newFixedThreadPool(4);
        this.server.setExecutor(this.executor);

        registerContexts();
    }

    private void registerContexts() {
        server.createContext("/", exchange -> handleSafely(exchange, this::handleHealth));
        server.createContext("/health", exchange -> handleSafely(exchange, this::handleHealth));
        server.createContext("/api/users/register", exchange -> handleSafely(exchange, this::handleRegister));
        server.createContext("/api/users/login", exchange -> handleSafely(exchange, this::handleLogin));
        server.createContext("/api/wallets/income", exchange -> handleSafely(exchange, this::handleIncome));
        server.createContext("/api/wallets/budget", exchange -> handleSafely(exchange, this::handleBudget));
        server.createContext("/api/wallets/expense", exchange -> handleSafely(exchange, this::handleExpense));
        server.createContext("/api/wallets", exchange -> handleSafely(exchange, this::handleGetWallet));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
        executor.shutdown();
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    @FunctionalInterface
    private interface ExchangeHandler {
        void handle(HttpExchange exchange) throws IOException;
    }

    private void handleSafely(HttpExchange exchange, ExchangeHandler handler) throws IOException {
        try {
            handler.handle(exchange);
        } catch (MethodNotAllowedException e) {
            sendError(exchange, 405, e.getMessage());
        } catch (IllegalArgumentException | JsonProcessingException | DateTimeParseException e) {
            sendError(exchange, 400, e.getMessage() != null ? e.getMessage() : "Invalid request");
        } catch (Exception e) {
            sendError(exchange, 500, "Internal server error");
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "personal-finance");
        sendJson(exchange, 200, body);
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        JsonNode json = readJsonBody(exchange);
        String login = requireText(json, "login");
        String password = requireText(json, "password");

        User user = authService.register(login, password);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("login", user.getLogin());
        sendJson(exchange, 201, body);
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        JsonNode json = readJsonBody(exchange);
        String login = requireText(json, "login");
        String password = requireText(json, "password");

        Optional<User> userOpt = authService.login(login, password);
        if (userOpt.isPresent()) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("authenticated", true);
            body.put("login", userOpt.get().getLogin());
            sendJson(exchange, 200, body);
        } else {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("authenticated", false);
            body.put("error", "Invalid credentials");
            sendJson(exchange, 401, body);
        }
    }

    private void handleIncome(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        JsonNode json = readJsonBody(exchange);
        String login = requireText(json, "login");
        double amount = requirePositiveDouble(json, "amount");
        String category = requireText(json, "category");
        LocalDate date = optionalDate(json);
        String description = optionalText(json, "description");

        Operation operation = financeService.addIncome(login, amount, category, date, description);
        sendJson(exchange, 201, operation);
    }

    private void handleBudget(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        JsonNode json = readJsonBody(exchange);
        String login = requireText(json, "login");
        String category = requireText(json, "category");
        double limit = requirePositiveDouble(json, "limit");

        financeService.setCategoryBudget(login, category, limit);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("login", login.trim().toLowerCase());
        body.put("category", category.trim());
        body.put("limit", limit);
        sendJson(exchange, 200, body);
    }

    private void handleExpense(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "POST");
        JsonNode json = readJsonBody(exchange);
        String login = requireText(json, "login");
        double amount = requirePositiveDouble(json, "amount");
        String category = requireText(json, "category");
        LocalDate date = optionalDate(json);
        String description = optionalText(json, "description");

        Operation operation = financeService.addExpense(login, amount, category, date, description);
        sendJson(exchange, 201, operation);
    }

    private void handleGetWallet(HttpExchange exchange) throws IOException {
        requireMethod(exchange, "GET");
        String login = getQueryParam(exchange, "login");
        if (login == null || login.trim().isEmpty()) {
            throw new IllegalArgumentException("Query parameter 'login' is required");
        }

        Wallet wallet = financeService.getWallet(login);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("userLogin", wallet.getUserLogin());
        body.put("balance", wallet.getBalance());
        body.put("totalIncome", wallet.getTotalIncome());
        body.put("totalExpense", wallet.getTotalExpense());
        body.put("categoryBudgets", wallet.getCategoryBudgets());
        body.put("operationsCount", wallet.getOperations().size());
        sendJson(exchange, 200, body);
    }

    private void requireMethod(HttpExchange exchange, String expectedMethod) {
        if (!expectedMethod.equalsIgnoreCase(exchange.getRequestMethod())) {
            throw new MethodNotAllowedException("Method " + exchange.getRequestMethod() + " is not allowed");
        }
    }

    private JsonNode readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readAllBytes();
            if (bytes.length == 0) {
                throw new IllegalArgumentException("Request body cannot be empty");
            }
            JsonNode node = objectMapper.readTree(bytes);
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("JSON object is required");
            }
            return node;
        }
    }

    private String requireText(JsonNode json, String field) {
        JsonNode node = json.get(field);
        if (node == null || node.isNull() || !node.isTextual() || node.asText().trim().isEmpty()) {
            throw new IllegalArgumentException("Field '" + field + "' is required");
        }
        return node.asText();
    }

    private String optionalText(JsonNode json, String field) {
        JsonNode node = json.get(field);
        if (node == null || node.isNull()) {
            return "";
        }
        return node.asText("");
    }

    private double requirePositiveDouble(JsonNode json, String field) {
        JsonNode node = json.get(field);
        if (node == null || node.isNull() || !node.isNumber()) {
            throw new IllegalArgumentException("Numeric field '" + field + "' is required");
        }
        return node.asDouble();
    }

    private LocalDate optionalDate(JsonNode json) {
        JsonNode node = json.get("date");
        if (node == null || node.isNull() || node.asText().trim().isEmpty()) {
            return LocalDate.now();
        }
        return LocalDate.parse(node.asText().trim());
    }

    private String getQueryParam(HttpExchange exchange, String name) {
        String rawQuery = exchange.getRequestURI().getRawQuery();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            String key = idx > 0 ? URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8) : URLDecoder.decode(pair, StandardCharsets.UTF_8);
            if (name.equals(key)) {
                return idx > 0 && pair.length() > idx + 1
                        ? URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8)
                        : "";
            }
        }
        return null;
    }

    private void sendError(HttpExchange exchange, int status, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);
        sendJson(exchange, status, body);
    }

    private void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] responseBytes = objectMapper.writeValueAsBytes(payload);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, responseBytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }

    private static class MethodNotAllowedException extends RuntimeException {
        MethodNotAllowedException(String message) {
            super(message);
        }
    }
}
