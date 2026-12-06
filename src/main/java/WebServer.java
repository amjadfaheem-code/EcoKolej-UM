import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;

public class WebServer {
    private static final int PORT = 8080;
    private EcoManager manager;
    private HttpServer server;

    public WebServer(EcoManager manager) {
        this.manager = manager;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Route 1: Serve index.html
        server.createContext("/", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendText(exchange, 405, "Method Not Allowed");
                return;
            }
            File htmlFile = new File("index.html");
            if (!htmlFile.exists()) {
                sendText(exchange, 404, "index.html not found in project root folder!");
                return;
            }
            byte[] bytes = Files.readAllBytes(htmlFile.toPath());
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        // Route 2: Return all users, stats, and records as JSON
        server.createContext("/api/data", exchange -> {
            String json = buildDashboardJson();
            sendJson(exchange, 200, json);
        });

        // Route 3: Log a new HabitLog
        server.createContext("/api/habit", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"ok\":false,\"message\":\"POST required\"}");
                return;
            }
            String body = readRequestBody(exchange);
            String userId = getFormParam(body, "userId");
            String title = getFormParam(body, "title");
            String category = getFormParam(body, "category");
            int points = 15;
            try {
                points = Integer.parseInt(getFormParam(body, "points"));
            } catch (NumberFormatException ignored) {}

            if (manager.findUserById(userId) == null) {
                sendJson(exchange, 400, "{\"ok\":false,\"message\":\"User ID not found.\"}");
                return;
            }

            String recordId = "R" + (100 + manager.getRecordCount() + 1);
            String today = LocalDate.now().toString();
            HabitLog log = new HabitLog(recordId, userId.toUpperCase(), title, today, category, points);

            if (manager.addRecord(log)) {
                FileStorage.saveData(manager);
                sendJson(exchange, 200, "{\"ok\":true,\"message\":\"Habit logged! +" + points + " EcoPoints awarded.\"}");
            } else {
                sendJson(exchange, 400, "{\"ok\":false,\"message\":\"Could not add habit record.\"}");
            }
        });

        // Route 4: Post a new SurplusItem
        server.createContext("/api/surplus", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"ok\":false,\"message\":\"POST required\"}");
                return;
            }
            String body = readRequestBody(exchange);
            String userId = getFormParam(body, "userId");
            String title = getFormParam(body, "title");
            String location = getFormParam(body, "location");

            if (manager.findUserById(userId) == null) {
                sendJson(exchange, 400, "{\"ok\":false,\"message\":\"User ID not found.\"}");
                return;
            }

            String recordId = "R" + (100 + manager.getRecordCount() + 1);
            String today = LocalDate.now().toString();
            SurplusItem item = new SurplusItem(recordId, userId.toUpperCase(), title, today, location, false, "NONE");

            if (manager.addRecord(item)) {
                FileStorage.saveData(manager);
                sendJson(exchange, 200, "{\"ok\":true,\"message\":\"Surplus item posted for campus pickup!\"}");
            } else {
                sendJson(exchange, 400, "{\"ok\":false,\"message\":\"Could not post surplus item.\"}");
            }
        });

        // Route 5: Claim an available SurplusItem
        server.createContext("/api/claim", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"ok\":false,\"message\":\"POST required\"}");
                return;
            }
            String body = readRequestBody(exchange);
            String recordId = getFormParam(body, "recordId");
            String claimerId = getFormParam(body, "claimerId");

            if (manager.claimSurplusItem(recordId, claimerId)) {
                FileStorage.saveData(manager);
                sendJson(exchange, 200, "{\"ok\":true,\"message\":\"Item claimed! +10 bonus EcoPoints awarded.\"}");
            } else {
                sendJson(exchange, 400, "{\"ok\":false,\"message\":\"Unable to claim item (check User ID or item status).\"}");
            }
        });

        // Route 6: Ask EcoAI (ILMU API + offline fallback)
        server.createContext("/api/ai", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"ok\":false,\"message\":\"POST required\"}");
                return;
            }
            String body = readRequestBody(exchange);
            String prompt = getFormParam(body, "prompt");

            String reply;
            boolean online = true;
            try {
                reply = AIHelper.ask(prompt);
            } catch (AIServiceException e) {
                online = false;
                reply = AIHelper.getOfflineFallback(prompt) + " (Reason: " + e.getMessage() + ")";
            }

            String json = "{\"ok\":true,\"online\":" + online + ",\"reply\":\"" + escapeJson(reply) + "\"}";
            sendJson(exchange, 200, json);
        });

        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ==================== JSON & FORM HELPERS ====================

    private String buildDashboardJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"totalUsers\":").append(manager.getUserCount()).append(",");
        sb.append("\"totalPoints\":").append(manager.getTotalEcoPoints()).append(",");
        sb.append("\"availableSurplus\":").append(manager.countAvailableSurplus()).append(",");

        // Serialize users array
        sb.append("\"users\":[");
        User[] users = manager.getUsers();
        for (int i = 0; i < manager.getUserCount(); i++) {
            if (i > 0) sb.append(",");
            User u = users[i];
            sb.append("{")
                    .append("\"userId\":\"").append(escapeJson(u.getUserId())).append("\",")
                    .append("\"name\":\"").append(escapeJson(u.getName())).append("\",")
                    .append("\"kolej\":\"").append(escapeJson(u.getKolej())).append("\",")
                    .append("\"role\":\"").append(escapeJson(u.getRole())).append("\",")
                    .append("\"points\":").append(u.getEcoPoints()).append(",")
                    .append("\"badge\":\"").append(escapeJson(u.getDashboardBadge())).append("\"")
                    .append("}");
        }
        sb.append("],");

        // Serialize records array
        sb.append("\"records\":[");
        EcoRecord[] records = manager.getRecords();
        for (int i = 0; i < manager.getRecordCount(); i++) {
            if (i > 0) sb.append(",");
            EcoRecord r = records[i];
            boolean claimable = (r instanceof SurplusItem) && !((SurplusItem) r).isClaimed();
            sb.append("{")
                    .append("\"recordId\":\"").append(escapeJson(r.getRecordId())).append("\",")
                    .append("\"type\":\"").append(escapeJson(r.getRecordType())).append("\",")
                    .append("\"authorId\":\"").append(escapeJson(r.getAuthorId())).append("\",")
                    .append("\"title\":\"").append(escapeJson(r.getTitle())).append("\",")
                    .append("\"date\":\"").append(escapeJson(r.getDate())).append("\",")
                    .append("\"summary\":\"").append(escapeJson(r.getDetailsSummary())).append("\",")
                    .append("\"claimable\":").append(claimable)
                    .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // Parses URL-encoded form strings like "userId=U001&title=Used+tumbler"
    private String getFormParam(String body, String key) {
        if (body == null || body.isEmpty()) return "";
        String[] pairs = body.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                if (k.equals(key)) {
                    return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8).trim();
                }
            }
        }
        return "";
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendText(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}