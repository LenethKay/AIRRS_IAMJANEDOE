package airrs;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Pure-JDK HTTP server entry point for the Java Web Application implementation of
 * I Am Jane Doe: AIRRS (Anonymous Incident Reporting and Response System).
 */
public class Main {
    private static final int MAX_BODY_BYTES = 4 * 1024 * 1024;
    private static final Set<String> REVOKED_TOKENS = ConcurrentHashMap.newKeySet();

    private final Summarizer templateSummarizer = new TemplateSummarizer();
    private final Summarizer advisorySummarizer = new GeminiSummarizer(templateSummarizer);
    private final ReportRepository repository = new ReportRepository(advisorySummarizer, templateSummarizer);
    private final Path webRoot = resolveWebRoot();

    public static void main(String[] args) throws Exception {
        int port = resolvePort();
        Main app = new Main();
        app.start(port);
    }

    private static int resolvePort() {
        String raw = System.getenv("PORT");
        if (raw != null && !raw.isBlank()) {
            try {
                return Integer.parseInt(raw.trim());
            } catch (NumberFormatException ignored) {
                // fallback
            }
        }
        return 8080;
    }

    private static Path resolveWebRoot() {
        List<Path> candidates = List.of(
            Path.of("java-app", "web"),
            Path.of("web"),
            Path.of("dist"),
            Path.of("..", "dist")
        );
        for (Path p : candidates) {
            Path normalized = p.toAbsolutePath().normalize();
            if (Files.isRegularFile(normalized.resolve("index.html"))) {
                return normalized;
            }
        }
        return null;
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.createContext("/", this::handleRequest);
        server.start();
        System.out.println("AIRRS Java Web Server listening on http://localhost:" + port);
        if (webRoot != null) {
            System.out.println("Serving frontend bundle from: " + webRoot);
        } else {
            System.out.println("Warning: No built web/ or dist/ bundle found; serving API endpoints only.");
        }
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        String rawPath = exchange.getRequestURI().getRawPath();
        String path = rawPath == null || rawPath.isEmpty() ? "/" : rawPath;
        String rawQuery = exchange.getRequestURI().getRawQuery();

        if (path.startsWith("/api/") || "/api".equals(path)) {
            Headers resHeaders = exchange.getResponseHeaders();
            resHeaders.set("X-Content-Type-Options", "nosniff");
            resHeaders.set("Referrer-Policy", "no-referrer");
            resHeaders.set("Cache-Control", "no-store");

            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            try {
                handleApi(exchange, method, path, parseQuery(rawQuery));
            } catch (AppException ex) {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("error", ex.getMessage());
                err.put("code", ex.getCode());
                sendJson(exchange, ex.getStatusCode(), err);
            } catch (IllegalArgumentException ex) {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("error", "Invalid JSON request body.");
                err.put("code", "INVALID_JSON");
                sendJson(exchange, 400, err);
            } catch (Exception ex) {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("error", ex.getMessage() != null ? ex.getMessage() : "Internal server error");
                err.put("code", "INTERNAL_ERROR");
                sendJson(exchange, 500, err);
            }
            return;
        }

        handleStatic(exchange, method, path);
    }

    private void handleApi(
        HttpExchange exchange,
        String method,
        String path,
        Map<String, String> query
    ) throws IOException {
        // Health check
        if ("GET".equals(method) && "/api/health".equals(path)) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("status", "ok");
            res.put("service", "AIRRS");
            res.put("runtime", "java");
            sendJson(exchange, 200, res);
            return;
        }

        // Public Community Feed
        if ("GET".equals(method) && "/api/reports".equals(path)) {
            String rawSession = getHeader(exchange, "x-session-id");
            String sessionId = (rawSession != null && !rawSession.isBlank()) ? rawSession.trim() : null;
            List<Map<String, Object>> reports = repository.filterPublicReports(
                query.get("search"),
                query.getOrDefault("threatLevel", "ALL"),
                query.getOrDefault("category", "ALL"),
                query.getOrDefault("location", "ALL"),
                query.getOrDefault("sort", "newest"),
                sessionId
            );
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("reports", reports);
            sendJson(exchange, 200, res);
            return;
        }

        // Submit anonymous report
        if ("POST".equals(method) && "/api/reports".equals(path)) {
            Map<String, Object> body = readJsonBody(exchange);
            Map<String, Object> result = repository.createReport(body);
            sendJson(exchange, 201, result);
            return;
        }

        // Corroborate ("Heard") or Flag post
        if ("POST".equals(method) && path.startsWith("/api/reports/")) {
            String rest = path.substring("/api/reports/".length());
            if (rest.endsWith("/heard")) {
                String id = decodeSegment(rest.substring(0, rest.length() - "/heard".length()));
                String sessionHeader = getHeader(exchange, "x-session-id");
                String sessionId = (sessionHeader != null && !sessionHeader.isBlank())
                    ? sessionHeader.trim()
                    : "anon-default";
                sendJson(exchange, 200, repository.corroborateReport(id, sessionId));
                return;
            }
            if (rest.endsWith("/flag")) {
                String id = decodeSegment(rest.substring(0, rest.length() - "/flag".length()));
                String sessionHeader = getHeader(exchange, "x-session-id");
                String sessionId = (sessionHeader != null && !sessionHeader.isBlank())
                    ? sessionHeader.trim()
                    : null;
                Map<String, Object> body = readJsonBody(exchange);
                String reason = JsonUtil.asString(body.get("reason"), "");
                sendJson(exchange, 200, repository.flagReport(id, reason, sessionId));
                return;
            }
        }

        // Undo Corroborate ("Heard") for this anonymous session
        if ("DELETE".equals(method) && path.startsWith("/api/reports/")) {
            String rest = path.substring("/api/reports/".length());
            if (rest.endsWith("/heard")) {
                String id = decodeSegment(rest.substring(0, rest.length() - "/heard".length()));
                String sessionHeader = getHeader(exchange, "x-session-id");
                String sessionId = (sessionHeader != null && !sessionHeader.isBlank())
                    ? sessionHeader.trim()
                    : "anon-default";
                sendJson(exchange, 200, repository.uncorroborateReport(id, sessionId));
                return;
            }
        }

        // Track report by private tracking code (hashed lookup)
        if ("GET".equals(method) && path.startsWith("/api/track/")) {
            String code = decodeSegment(path.substring("/api/track/".length()));
            sendJson(exchange, 200, repository.findByCode(code));
            return;
        }

        // Community Insights (clusters, 2D hotspot matrix, status summary)
        if ("GET".equals(method) && "/api/insights".equals(path)) {
            sendJson(exchange, 200, repository.getInsights());
            return;
        }

        // Static Safety Hub & Hotlines
        if ("GET".equals(method) && "/api/safety-hub".equals(path)) {
            List<Map<String, Object>> tipMaps = new ArrayList<>();
            for (SafetyTip tip : SafetyTip.SAFETY_HUB_TIPS) {
                tipMaps.add(tip.toDTO());
            }
            List<Map<String, Object>> hotlineMaps = new ArrayList<>();
            for (AirrsModels.HotlineContactDTO h : SafetyTip.HOTLINE_DIRECTORY) {
                hotlineMaps.add(h.toMap());
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("tips", tipMaps);
            res.put("hotlines", hotlineMaps);
            sendJson(exchange, 200, res);
            return;
        }

        // Authentication endpoints
        if ("POST".equals(method) && "/api/auth/login".equals(path)) {
            Map<String, Object> body = readJsonBody(exchange);
            String username = JsonUtil.asString(body.get("username"), "");
            String password = JsonUtil.asString(body.get("password"), "");
            User user = repository.authenticateUser(username, password);
            String token = SecurityUtil.signToken(user.getUsername(), user.getRole());

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("token", token);
            res.put("user", user.toProfileDTO());
            sendJson(exchange, 200, res);
            return;
        }

        if ("POST".equals(method) && "/api/auth/logout".equals(path)) {
            String token = extractBearerToken(exchange);
            if (!token.isEmpty()) {
                REVOKED_TOKENS.add(token);
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("ok", true);
            sendJson(exchange, 200, res);
            return;
        }

        if ("GET".equals(method) && "/api/auth/me".equals(path)) {
            String token = extractBearerToken(exchange);
            SecurityUtil.TokenPayload payload = verifyActiveToken(token);
            User user = payload == null ? null : repository.getUserByUsername(payload.username);
            if (user != null && user.isActive()) {
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("user", user.toProfileDTO());
                sendJson(exchange, 200, res);
            } else {
                sendRawJson(exchange, 200, "{\"user\":null}");
            }
            return;
        }

        // Authority routes
        if ("GET".equals(method) && "/api/authority/reports".equals(path)) {
            User user = requireAuth(exchange, UserRole.AUTHORITY);
            List<Map<String, Object>> reports = repository.getAuthorityReports(
                user,
                query.get("search"),
                query.getOrDefault("status", "ALL")
            );
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("reports", reports);
            sendJson(exchange, 200, res);
            return;
        }

        if ("PATCH".equals(method) && path.startsWith("/api/authority/reports/")) {
            User user = requireAuth(exchange, UserRole.AUTHORITY);
            String id = decodeSegment(path.substring("/api/authority/reports/".length()));
            Map<String, Object> body = readJsonBody(exchange);
            Map<String, Object> updated = repository.authorityUpdateReport(user, id, body);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("report", updated);
            sendJson(exchange, 200, res);
            return;
        }

        if ("POST".equals(method) && "/api/authority/patterns/ai-summary".equals(path)) {
            User user = requireAuth(exchange, UserRole.AUTHORITY);
            Map<String, Object> body = readJsonBody(exchange);
            String clusterId = JsonUtil.asString(body.get("clusterId"), "");
            AirrsModels.SummaryResult result = repository.generatePatternAiSummary(user, clusterId);
            sendJson(exchange, 200, result.toMap());
            return;
        }

        if ("POST".equals(method) && "/api/authority/summary/overview".equals(path)) {
            User user = requireAuth(exchange, UserRole.AUTHORITY);
            AirrsModels.SummaryResult result = repository.generateOverviewSummary(user);
            sendJson(exchange, 200, result.toMap());
            return;
        }

        // Admin routes
        if ("GET".equals(method) && "/api/admin/flagged".equals(path)) {
            User user = requireAuth(exchange, UserRole.ADMIN);
            sendJson(exchange, 200, repository.getAdminFlaggedQueue(user));
            return;
        }

        if ("POST".equals(method)
            && path.startsWith("/api/admin/flagged/")
            && path.endsWith("/review")) {
            User user = requireAuth(exchange, UserRole.ADMIN);
            String id = decodeSegment(
                path.substring("/api/admin/flagged/".length(), path.length() - "/review".length())
            );
            Map<String, Object> body = readJsonBody(exchange);
            ModerationAction action = ModerationAction.fromString(JsonUtil.asString(body.get("action")));
            String reason = JsonUtil.asString(body.get("reason"), "");
            Map<String, Object> log = repository.adminReviewFlagged(user, id, action, reason);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("log", log);
            sendJson(exchange, 200, res);
            return;
        }

        if ("GET".equals(method) && "/api/admin/authorities".equals(path)) {
            User user = requireAuth(exchange, UserRole.ADMIN);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("authorities", repository.listAuthorityAccounts(user));
            sendJson(exchange, 200, res);
            return;
        }

        if ("POST".equals(method) && "/api/admin/authorities".equals(path)) {
            User user = requireAuth(exchange, UserRole.ADMIN);
            Map<String, Object> body = readJsonBody(exchange);
            Map<String, Object> account = repository.createAuthorityAccount(user, body);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("account", account);
            sendJson(exchange, 201, res);
            return;
        }

        if ("PATCH".equals(method) && path.startsWith("/api/admin/authorities/")) {
            User user = requireAuth(exchange, UserRole.ADMIN);
            String id = decodeSegment(path.substring("/api/admin/authorities/".length()));
            Map<String, Object> body = readJsonBody(exchange);
            Object activeObj = body.get("active");
            if (!(activeObj instanceof Boolean activeBool)) {
                throw new InvalidReportException("Active status boolean is required.");
            }
            Map<String, Object> account = repository.toggleAuthorityStatus(user, id, activeBool);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("account", account);
            sendJson(exchange, 200, res);
            return;
        }

        // Unknown API route
        Map<String, Object> notFound = new LinkedHashMap<>();
        notFound.put("error", "API endpoint not found.");
        notFound.put("code", "NOT_FOUND");
        sendJson(exchange, 404, notFound);
    }

    private void handleStatic(HttpExchange exchange, String method, String path) throws IOException {
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        if (webRoot == null) {
            byte[] msg = "AIRRS Java API server is running. Build frontend assets into java-app/web/ to serve UI."
                .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, msg.length);
            if ("GET".equals(method)) {
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(msg);
                }
            } else {
                exchange.close();
            }
            return;
        }

        String relPath = "/".equals(path) ? "index.html" : path.replaceFirst("^/+", "");
        Path resolved = webRoot.resolve(relPath).normalize();
        if (!resolved.startsWith(webRoot) || !Files.isRegularFile(resolved)) {
            resolved = webRoot.resolve("index.html");
        }

        byte[] content = Files.readAllBytes(resolved);
        exchange.getResponseHeaders().set("Content-Type", guessMimeType(resolved));
        exchange.sendResponseHeaders(200, content.length);
        if ("GET".equals(method)) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(content);
            }
        } else {
            exchange.close();
        }
    }

    private User requireAuth(HttpExchange exchange, UserRole requiredRole) {
        String token = extractBearerToken(exchange);
        SecurityUtil.TokenPayload payload = verifyActiveToken(token);
        if (payload == null) {
            throw new UnauthorizedAccessException("Authentication required. Please sign in.");
        }
        User user = repository.getUserByUsername(payload.username);
        if (user == null || !user.isActive()) {
            throw new UnauthorizedAccessException("Account is inactive or no longer valid.");
        }
        if (requiredRole != null && !user.hasPermission(requiredRole)) {
            throw new UnauthorizedAccessException("This action requires " + requiredRole.name() + " access.");
        }
        return user;
    }

    private static SecurityUtil.TokenPayload verifyActiveToken(String token) {
        if (token == null || token.isEmpty() || REVOKED_TOKENS.contains(token)) {
            return null;
        }
        return SecurityUtil.verifyToken(token);
    }

    private static String extractBearerToken(HttpExchange exchange) {
        String auth = getHeader(exchange, "Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        return "";
    }

    private static String getHeader(HttpExchange exchange, String name) {
        return exchange.getRequestHeaders().getFirst(name);
    }

    private static Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int total = 0;
            int read;
            while ((read = is.read(chunk)) != -1) {
                total += read;
                if (total > MAX_BODY_BYTES) {
                    throw new AppException("Request payload exceeds 4 MB limit.", 413, "PAYLOAD_TOO_LARGE");
                }
                buffer.write(chunk, 0, read);
            }
            String raw = buffer.toString(StandardCharsets.UTF_8);
            if (raw.isBlank()) {
                return new LinkedHashMap<>();
            }
            return JsonUtil.parseObject(raw);
        }
    }

    private static void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        sendRawJson(exchange, status, JsonUtil.stringify(payload));
    }

    private static void sendRawJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return Collections.emptyMap();
        }
        Map<String, String> map = new LinkedHashMap<>();
        for (String pair : rawQuery.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String key = eq >= 0 ? decodeSegment(pair.substring(0, eq)) : decodeSegment(pair);
            String val = eq >= 0 ? decodeSegment(pair.substring(eq + 1)) : "";
            map.put(key, val);
        }
        return map;
    }

    private static String decodeSegment(String raw) {
        return URLDecoder.decode(raw, StandardCharsets.UTF_8);
    }

    private static String guessMimeType(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".js") || name.endsWith(".mjs")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".webp")) return "image/webp";
        if (name.endsWith(".ico")) return "image/x-icon";
        if (name.endsWith(".woff2")) return "font/woff2";
        if (name.endsWith(".woff")) return "font/woff";
        if (name.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }
}
