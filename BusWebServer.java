import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.*;
import java.util.*;
import java.util.concurrent.Executors;

public class BusWebServer {

    private static final int PORT = getEnvInt("PORT", 8080);
    private static final String URL = getEnv("DB_URL", "jdbc:mysql://localhost:3306/pv");
    private static final String USER = getEnv("DB_USER", "root");
    private static final String PASSWORD = getEnv("DB_PASSWORD", "mounith@2006");

    private static String getEnv(String key, String defaultVal) {
        String val = System.getenv(key);
        return (val != null && !val.trim().isEmpty()) ? val.trim() : defaultVal;
    }

    private static int getEnvInt(String key, int defaultVal) {
        String val = System.getenv(key);
        if (val != null && !val.trim().isEmpty()) {
            try {
                return Integer.parseInt(val.trim());
            } catch (NumberFormatException ignored) {}
        }
        return defaultVal;
    }

    public static void main(String[] args) throws IOException {
        // Test database connection on startup
        try (Connection conn = getConnection()) {
            System.out.println("[INFO] Database connected successfully to " + URL);
        } catch (SQLException e) {
            System.err.println("[WARN] Database connection check: " + e.getMessage());
            System.err.println("[WARN] Server will continue, ensure MySQL is running on localhost:3306");
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // API Endpoints
        server.createContext("/api/routes", new RoutesHandler());
        server.createContext("/api/buses", new BusesHandler());
        server.createContext("/api/all-buses", new AllBusesHandler());
        server.createContext("/api/seats", new SeatsHandler());
        server.createContext("/api/book", new BookHandler());
        server.createContext("/api/pnr", new PnrHandler());
        server.createContext("/api/cancel", new CancelHandler());
        server.createContext("/api/admin/stats", new AdminStatsHandler());

        // Static Files Handler
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("==================================================");
        System.out.println("🚀 Bus Management System Web Server Started!");
        System.out.println("👉 Access URL: http://localhost:" + PORT);
        System.out.println("==================================================");
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {}
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // ==================== CORS & UTILITY HELPERS ====================

    private static void enableCORS(HttpExchange exchange) {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        enableCORS(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            if (pair.length == 2) {
                try {
                    map.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8.name()),
                            URLDecoder.decode(pair[1], StandardCharsets.UTF_8.name()));
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = is.read(buffer)) != -1) {
                baos.write(buffer, 0, len);
            }
            return baos.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\b", "\\b")
                  .replace("\f", "\\f")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }

    // ==================== STATIC FILE HANDLER ====================

    static class StaticFileHandler implements HttpHandler {
        private final File publicDir = new File("public");

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            File file = new File(publicDir, path.substring(1)).getCanonicalFile();
            // Prevent directory traversal
            if (!file.getPath().startsWith(publicDir.getCanonicalPath()) || !file.exists() || file.isDirectory()) {
                File fallback = new File(publicDir, "index.html");
                if (fallback.exists()) {
                    file = fallback;
                } else {
                    String msg = "404 Not Found";
                    exchange.sendResponseHeaders(404, msg.length());
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(msg.getBytes());
                    }
                    return;
                }
            }

            String mime = Files.probeContentType(file.toPath());
            if (mime == null) {
                if (file.getName().endsWith(".js")) mime = "application/javascript";
                else if (file.getName().endsWith(".css")) mime = "text/css";
                else if (file.getName().endsWith(".html")) mime = "text/html; charset=UTF-8";
                else if (file.getName().endsWith(".svg")) mime = "image/svg+xml";
                else mime = "application/octet-stream";
            }

            enableCORS(exchange);
            exchange.getResponseHeaders().set("Content-Type", mime);
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            exchange.sendResponseHeaders(200, fileBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(fileBytes);
            }
        }
    }

    // ==================== API HANDLERS ====================

    // GET /api/routes
    static class RoutesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String query = "SELECT DISTINCT source, destination FROM routes ORDER BY source, destination";
            StringBuilder json = new StringBuilder("[");

            try (Connection conn = getConnection();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(query)) {

                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    json.append("{")
                        .append("\"source\":\"").append(escapeJson(rs.getString("source"))).append("\",")
                        .append("\"destination\":\"").append(escapeJson(rs.getString("destination"))).append("\"")
                        .append("}");
                }
            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                return;
            }

            json.append("]");
            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // GET /api/all-buses
    static class AllBusesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String query = "SELECT b.bus_id, b.bus_name, b.bus_type, r.source, r.destination, " +
                           "COUNT(s.seat_id) AS total_seats, " +
                           "COUNT(CASE WHEN s.status = 0 THEN 1 END) AS available_seats " +
                           "FROM buses b " +
                           "JOIN routes r ON b.route_id = r.route_id " +
                           "LEFT JOIN seats s ON b.bus_id = s.bus_id " +
                           "GROUP BY b.bus_id, b.bus_name, b.bus_type, r.source, r.destination " +
                           "ORDER BY b.bus_id";

            StringBuilder json = new StringBuilder("[");
            try (Connection conn = getConnection();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(query)) {

                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    int busId = rs.getInt("bus_id");
                    String type = rs.getString("bus_type");
                    int price = calculateEstimatedFare(type);
                    json.append("{")
                        .append("\"bus_id\":").append(busId).append(",")
                        .append("\"bus_name\":\"").append(escapeJson(rs.getString("bus_name"))).append("\",")
                        .append("\"bus_type\":\"").append(escapeJson(type)).append("\",")
                        .append("\"source\":\"").append(escapeJson(rs.getString("source"))).append("\",")
                        .append("\"destination\":\"").append(escapeJson(rs.getString("destination"))).append("\",")
                        .append("\"total_seats\":").append(rs.getInt("total_seats")).append(",")
                        .append("\"available_seats\":").append(rs.getInt("available_seats")).append(",")
                        .append("\"fare\":").append(price).append(",")
                        .append("\"departure\":\"08:30 PM\",")
                        .append("\"arrival\":\"05:45 AM\",")
                        .append("\"duration\":\"9h 15m\",")
                        .append("\"rating\":4.8")
                        .append("}");
                }
            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                return;
            }

            json.append("]");
            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // GET /api/buses?source=X&destination=Y
    static class BusesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String source = params.getOrDefault("source", "").trim();
            String destination = params.getOrDefault("destination", "").trim();

            if (source.isEmpty() || destination.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"error\":\"Source and destination query parameters are required.\"}");
                return;
            }

            String query = "SELECT b.bus_id, b.bus_name, b.bus_type, r.source, r.destination, " +
                           "COUNT(s.seat_id) AS total_seats, " +
                           "COUNT(CASE WHEN s.status = 0 THEN 1 END) AS available_seats " +
                           "FROM buses b " +
                           "JOIN routes r ON b.route_id = r.route_id " +
                           "LEFT JOIN seats s ON b.bus_id = s.bus_id " +
                           "WHERE LOWER(r.source) = LOWER(?) AND LOWER(r.destination) = LOWER(?) " +
                           "GROUP BY b.bus_id, b.bus_name, b.bus_type, r.source, r.destination " +
                           "ORDER BY b.bus_id";

            StringBuilder json = new StringBuilder("[");

            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(query)) {

                ps.setString(1, source);
                ps.setString(2, destination);

                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    int idx = 0;
                    while (rs.next()) {
                        if (!first) json.append(",");
                        first = false;
                        int busId = rs.getInt("bus_id");
                        String busName = rs.getString("bus_name");
                        String busType = rs.getString("bus_type");
                        int totalSeats = rs.getInt("total_seats");
                        int availableSeats = rs.getInt("available_seats");
                        int fare = calculateEstimatedFare(busType);

                        String departure = (idx % 2 == 0) ? "09:00 PM" : "10:30 PM";
                        String arrival = (idx % 2 == 0) ? "06:15 AM" : "07:45 AM";
                        String duration = "9h 15m";
                        double rating = 4.5 + (idx * 0.2 % 0.5);

                        json.append("{")
                            .append("\"bus_id\":").append(busId).append(",")
                            .append("\"bus_name\":\"").append(escapeJson(busName)).append("\",")
                            .append("\"bus_type\":\"").append(escapeJson(busType)).append("\",")
                            .append("\"source\":\"").append(escapeJson(rs.getString("source"))).append("\",")
                            .append("\"destination\":\"").append(escapeJson(rs.getString("destination"))).append("\",")
                            .append("\"total_seats\":").append(totalSeats).append(",")
                            .append("\"available_seats\":").append(availableSeats).append(",")
                            .append("\"fare\":").append(fare).append(",")
                            .append("\"departure\":\"").append(departure).append("\",")
                            .append("\"arrival\":\"").append(arrival).append("\",")
                            .append("\"duration\":\"").append(duration).append("\",")
                            .append("\"rating\":").append(String.format(Locale.US, "%.1f", rating))
                            .append("}");
                        idx++;
                    }
                }
            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                return;
            }

            json.append("]");
            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // GET /api/seats?busId=X
    static class SeatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String busIdStr = params.get("busId");

            if (busIdStr == null || busIdStr.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"error\":\"busId query parameter is required.\"}");
                return;
            }

            int busId;
            try {
                busId = Integer.parseInt(busIdStr);
            } catch (NumberFormatException e) {
                sendJsonResponse(exchange, 400, "{\"error\":\"Invalid busId parameter.\"}");
                return;
            }

            String busQuery = "SELECT bus_name, bus_type FROM buses WHERE bus_id = ?";
            String seatQuery = "SELECT seat_id, row_no, col_no, seat_label, status " +
                               "FROM seats WHERE bus_id = ? ORDER BY row_no, col_no";

            StringBuilder json = new StringBuilder("{");

            try (Connection conn = getConnection();
                 PreparedStatement busPs = conn.prepareStatement(busQuery);
                 PreparedStatement seatPs = conn.prepareStatement(seatQuery)) {

                busPs.setInt(1, busId);
                String busName = "Unknown";
                String busType = "Standard";
                try (ResultSet rs = busPs.executeQuery()) {
                    if (rs.next()) {
                        busName = rs.getString("bus_name");
                        busType = rs.getString("bus_type");
                    }
                }

                json.append("\"bus_id\":").append(busId).append(",")
                    .append("\"bus_name\":\"").append(escapeJson(busName)).append("\",")
                    .append("\"bus_type\":\"").append(escapeJson(busType)).append("\",")
                    .append("\"fare\":").append(calculateEstimatedFare(busType)).append(",")
                    .append("\"seats\":[");

                seatPs.setInt(1, busId);
                try (ResultSet rs = seatPs.executeQuery()) {
                    boolean first = true;
                    int availableCount = 0;
                    int bookedCount = 0;
                    while (rs.next()) {
                        if (!first) json.append(",");
                        first = false;
                        int status = rs.getInt("status");
                        if (status == 0) availableCount++;
                        else bookedCount++;

                        json.append("{")
                            .append("\"seat_id\":").append(rs.getInt("seat_id")).append(",")
                            .append("\"row_no\":").append(rs.getInt("row_no")).append(",")
                            .append("\"col_no\":").append(rs.getInt("col_no")).append(",")
                            .append("\"seat_label\":\"").append(escapeJson(rs.getString("seat_label"))).append("\",")
                            .append("\"status\":").append(status)
                            .append("}");
                    }
                    json.append("],")
                        .append("\"available_count\":").append(availableCount).append(",")
                        .append("\"booked_count\":").append(bookedCount).append(",")
                        .append("\"total_count\":").append(availableCount + bookedCount);
                }

                json.append("}");
                sendJsonResponse(exchange, 200, json.toString());

            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // POST /api/book
    // Expected JSON body:
    // {
    //   "bus_id": 1,
    //   "source": "Chennai",
    //   "destination": "Karur",
    //   "journey_date": "2026-08-28",
    //   "passengers": [
    //      {"seat_id": 1, "seat_label": "A1", "name": "John Doe", "email": "john@example.com", "phone_no": "9876543210", "gender": "Male"},
    //      ...
    //   ]
    // }
    static class BookHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 405, "{\"error\":\"Only POST method is allowed.\"}");
                return;
            }

            String body = readRequestBody(exchange);
            if (body == null || body.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"error\":\"Request body cannot be empty.\"}");
                return;
            }

            try {
                // Parse JSON payload
                int busId = extractInt(body, "bus_id");
                String source = extractString(body, "source");
                String destination = extractString(body, "destination");
                String journeyDate = extractString(body, "journey_date");
                if (journeyDate == null || journeyDate.isEmpty()) {
                    journeyDate = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
                }

                List<Map<String, String>> passengers = extractPassengerList(body);

                if (busId <= 0 || source.isEmpty() || destination.isEmpty() || passengers.isEmpty()) {
                    sendJsonResponse(exchange, 400, "{\"error\":\"Missing required booking information or passengers list.\"}");
                    return;
                }

                // Execute ACID Transaction
                try (Connection conn = getConnection()) {
                    conn.setAutoCommit(false);

                    try {
                        // 1. Generate unique 6-digit PNR
                        int pnr = generateUniquePNR(conn);

                        // 2. Insert into bookings
                        String insertBookingSql = "INSERT INTO bookings (pnr, bus_id, source, destination, booking_date, journey_date) " +
                                                  "VALUES (?, ?, ?, ?, NOW(), ?)";
                        int bookingId;
                        try (PreparedStatement ps = conn.prepareStatement(insertBookingSql, Statement.RETURN_GENERATED_KEYS)) {
                            ps.setInt(1, pnr);
                            ps.setInt(2, busId);
                            ps.setString(3, source);
                            ps.setString(4, destination);
                            ps.setString(5, journeyDate);
                            ps.executeUpdate();
                            try (ResultSet keys = ps.getGeneratedKeys()) {
                                if (!keys.next()) {
                                    throw new SQLException("Failed to retrieve generated booking ID.");
                                }
                                bookingId = keys.getInt(1);
                            }
                        }

                        // 3. For each passenger, verify seat availability, update seat status to 1, and insert passenger record
                        String seatUpdateSql = "UPDATE seats SET status = 1 WHERE seat_id = ? AND status = 0";
                        String insertPassengerSql = "INSERT INTO booking_passengers (booking_id, seat_id, name, email, phone_no, gender) " +
                                                    "VALUES (?, ?, ?, ?, ?, ?)";

                        for (Map<String, String> p : passengers) {
                            int seatId = Integer.parseInt(p.get("seat_id"));
                            String seatLabel = p.getOrDefault("seat_label", "Seat#" + seatId);
                            String name = p.getOrDefault("name", "Passenger");
                            String email = p.getOrDefault("email", "");
                            String phone = p.getOrDefault("phone_no", "");
                            String gender = p.getOrDefault("gender", "Other");

                            // Update seat
                            try (PreparedStatement psSeat = conn.prepareStatement(seatUpdateSql)) {
                                psSeat.setInt(1, seatId);
                                int updated = psSeat.executeUpdate();
                                if (updated == 0) {
                                    throw new SQLException("Seat " + seatLabel + " (ID: " + seatId + ") is already booked or unavailable!");
                                }
                            }

                            // Insert passenger
                            try (PreparedStatement psPass = conn.prepareStatement(insertPassengerSql)) {
                                psPass.setInt(1, bookingId);
                                psPass.setInt(2, seatId);
                                psPass.setString(3, name);
                                psPass.setString(4, email);
                                psPass.setString(5, phone);
                                psPass.setString(6, gender);
                                psPass.executeUpdate();
                            }
                        }

                        conn.commit();
                        conn.setAutoCommit(true);

                        // Return Success JSON
                        String respJson = "{" +
                                "\"success\":true," +
                                "\"message\":\"Booking confirmed successfully!\"," +
                                "\"pnr\":" + pnr + "," +
                                "\"booking_id\":" + bookingId + "," +
                                "\"passenger_count\":" + passengers.size() +
                                "}";
                        sendJsonResponse(exchange, 200, respJson);

                    } catch (Exception e) {
                        conn.rollback();
                        conn.setAutoCommit(true);
                        sendJsonResponse(exchange, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                    }
                }

            } catch (Exception e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"Server error: " + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // GET /api/pnr?pnr=X
    static class PnrHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String pnrStr = params.get("pnr");

            if (pnrStr == null || pnrStr.trim().isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"error\":\"PNR parameter is required.\"}");
                return;
            }

            int pnr;
            try {
                pnr = Integer.parseInt(pnrStr.trim());
            } catch (NumberFormatException e) {
                sendJsonResponse(exchange, 400, "{\"error\":\"PNR must be a numeric value.\"}");
                return;
            }

            String query = "SELECT b.booking_id, b.pnr, b.source, b.destination, b.booking_date, b.journey_date, " +
                           "bus.bus_id, bus.bus_name, bus.bus_type, " +
                           "s.seat_id, s.seat_label, " +
                           "bp.passenger_id, bp.name, bp.email, bp.phone_no, bp.gender " +
                           "FROM bookings b " +
                           "JOIN buses bus ON b.bus_id = bus.bus_id " +
                           "JOIN booking_passengers bp ON b.booking_id = bp.booking_id " +
                           "JOIN seats s ON bp.seat_id = s.seat_id " +
                           "WHERE b.pnr = ? " +
                           "ORDER BY bp.passenger_id";

            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(query)) {

                ps.setInt(1, pnr);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        sendJsonResponse(exchange, 404, "{\"error\":\"No booking found for PNR " + pnr + ".\"}");
                        return;
                    }

                    int bookingId = rs.getInt("booking_id");
                    String source = rs.getString("source");
                    String destination = rs.getString("destination");
                    String bookingDate = rs.getString("booking_date");
                    String journeyDate = rs.getString("journey_date");
                    String busName = rs.getString("bus_name");
                    String busType = rs.getString("bus_type");
                    int busId = rs.getInt("bus_id");
                    int fare = calculateEstimatedFare(busType);

                    StringBuilder json = new StringBuilder("{")
                        .append("\"success\":true,")
                        .append("\"pnr\":").append(pnr).append(",")
                        .append("\"booking_id\":").append(bookingId).append(",")
                        .append("\"bus_id\":").append(busId).append(",")
                        .append("\"bus_name\":\"").append(escapeJson(busName)).append("\",")
                        .append("\"bus_type\":\"").append(escapeJson(busType)).append("\",")
                        .append("\"source\":\"").append(escapeJson(source)).append("\",")
                        .append("\"destination\":\"").append(escapeJson(destination)).append("\",")
                        .append("\"booking_date\":\"").append(escapeJson(bookingDate)).append("\",")
                        .append("\"journey_date\":\"").append(escapeJson(journeyDate != null ? journeyDate : "Upcoming")).append("\",")
                        .append("\"fare\":").append(fare).append(",")
                        .append("\"passengers\":[");

                    boolean first = true;
                    int count = 0;
                    do {
                        if (!first) json.append(",");
                        first = false;
                        count++;
                        json.append("{")
                            .append("\"passenger_id\":").append(rs.getInt("passenger_id")).append(",")
                            .append("\"seat_id\":").append(rs.getInt("seat_id")).append(",")
                            .append("\"seat_label\":\"").append(escapeJson(rs.getString("seat_label"))).append("\",")
                            .append("\"name\":\"").append(escapeJson(rs.getString("name"))).append("\",")
                            .append("\"email\":\"").append(escapeJson(rs.getString("email"))).append("\",")
                            .append("\"phone_no\":\"").append(escapeJson(rs.getString("phone_no"))).append("\",")
                            .append("\"gender\":\"").append(escapeJson(rs.getString("gender"))).append("\"")
                            .append("}");
                    } while (rs.next());

                    json.append("],")
                        .append("\"total_passengers\":").append(count).append(",")
                        .append("\"total_amount\":").append(count * fare)
                        .append("}");

                    sendJsonResponse(exchange, 200, json.toString());
                }

            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // POST /api/cancel
    // Body: {"pnr": 123456}
    static class CancelHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 405, "{\"error\":\"Only POST method is allowed.\"}");
                return;
            }

            String body = readRequestBody(exchange);
            int pnr = extractInt(body, "pnr");

            if (pnr <= 0) {
                sendJsonResponse(exchange, 400, "{\"error\":\"Valid PNR is required.\"}");
                return;
            }

            String findQuery = "SELECT booking_id, bus_id, source, destination FROM bookings WHERE pnr = ?";

            try (Connection conn = getConnection()) {
                int bookingId;
                try (PreparedStatement ps = conn.prepareStatement(findQuery)) {
                    ps.setInt(1, pnr);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            sendJsonResponse(exchange, 404, "{\"error\":\"PNR " + pnr + " not found.\"}");
                            return;
                        }
                        bookingId = rs.getInt("booking_id");
                    }
                }

                conn.setAutoCommit(false);
                try {
                    // 1. Release seats back to status = 0
                    String releaseSql = "UPDATE seats s " +
                                        "JOIN booking_passengers bp ON s.seat_id = bp.seat_id " +
                                        "SET s.status = 0 WHERE bp.booking_id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(releaseSql)) {
                        ps.setInt(1, bookingId);
                        ps.executeUpdate();
                    }

                    // 2. Delete booking_passengers
                    String delPassSql = "DELETE FROM booking_passengers WHERE booking_id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(delPassSql)) {
                        ps.setInt(1, bookingId);
                        ps.executeUpdate();
                    }

                    // 3. Delete booking
                    String delBookSql = "DELETE FROM bookings WHERE booking_id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(delBookSql)) {
                        ps.setInt(1, bookingId);
                        ps.executeUpdate();
                    }

                    conn.commit();
                    conn.setAutoCommit(true);

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Booking for PNR " + pnr + " cancelled successfully. Seats have been released.\"}");

                } catch (Exception e) {
                    conn.rollback();
                    conn.setAutoCommit(true);
                    sendJsonResponse(exchange, 500, "{\"error\":\"Cancellation failed: " + escapeJson(e.getMessage()) + "\"}");
                }

            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // GET /api/admin/stats
    static class AdminStatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                enableCORS(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            try (Connection conn = getConnection()) {
                int totalBuses = 0;
                int totalRoutes = 0;
                int totalSeats = 0;
                int bookedSeats = 0;
                int totalBookings = 0;
                int totalPassengers = 0;

                try (Statement st = conn.createStatement()) {
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM buses")) {
                        if (rs.next()) totalBuses = rs.getInt(1);
                    }
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM routes")) {
                        if (rs.next()) totalRoutes = rs.getInt(1);
                    }
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*), COUNT(CASE WHEN status=1 THEN 1 END) FROM seats")) {
                        if (rs.next()) {
                            totalSeats = rs.getInt(1);
                            bookedSeats = rs.getInt(2);
                        }
                    }
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM bookings")) {
                        if (rs.next()) totalBookings = rs.getInt(1);
                    }
                    try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM booking_passengers")) {
                        if (rs.next()) totalPassengers = rs.getInt(1);
                    }
                }

                // Recent 10 bookings
                StringBuilder recent = new StringBuilder("[");
                String recentSql = "SELECT b.pnr, b.source, b.destination, b.booking_date, bus.bus_name, bus.bus_type, " +
                                   "COUNT(bp.passenger_id) AS passenger_count " +
                                   "FROM bookings b " +
                                   "JOIN buses bus ON b.bus_id = bus.bus_id " +
                                   "LEFT JOIN booking_passengers bp ON b.booking_id = bp.booking_id " +
                                   "GROUP BY b.booking_id, b.pnr, b.source, b.destination, b.booking_date, bus.bus_name, bus.bus_type " +
                                   "ORDER BY b.booking_id DESC LIMIT 10";

                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery(recentSql)) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) recent.append(",");
                        first = false;
                        recent.append("{")
                              .append("\"pnr\":").append(rs.getInt("pnr")).append(",")
                              .append("\"source\":\"").append(escapeJson(rs.getString("source"))).append("\",")
                              .append("\"destination\":\"").append(escapeJson(rs.getString("destination"))).append("\",")
                              .append("\"bus_name\":\"").append(escapeJson(rs.getString("bus_name"))).append("\",")
                              .append("\"bus_type\":\"").append(escapeJson(rs.getString("bus_type"))).append("\",")
                              .append("\"booking_date\":\"").append(escapeJson(rs.getString("booking_date"))).append("\",")
                              .append("\"passengers\":").append(rs.getInt("passenger_count"))
                              .append("}");
                    }
                }
                recent.append("]");

                String json = "{" +
                    "\"total_buses\":" + totalBuses + "," +
                    "\"total_routes\":" + totalRoutes + "," +
                    "\"total_seats\":" + totalSeats + "," +
                    "\"booked_seats\":" + bookedSeats + "," +
                    "\"available_seats\":" + (totalSeats - bookedSeats) + "," +
                    "\"occupancy_rate\":" + (totalSeats > 0 ? (bookedSeats * 100 / totalSeats) : 0) + "," +
                    "\"total_bookings\":" + totalBookings + "," +
                    "\"total_passengers\":" + totalPassengers + "," +
                    "\"recent_bookings\":" + recent.toString() +
                    "}";

                sendJsonResponse(exchange, 200, json);

            } catch (SQLException e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // ==================== HELPER METHODS ====================

    private static int calculateEstimatedFare(String busType) {
        if (busType == null) return 450;
        String t = busType.toLowerCase();
        if (t.contains("ac") && t.contains("sleeper")) return 850;
        if (t.contains("ac") && t.contains("seater")) return 650;
        if (t.contains("sleeper")) return 550;
        return 400;
    }

    private static int generateUniquePNR(Connection conn) throws SQLException {
        Random random = new Random();
        String query = "SELECT pnr FROM bookings WHERE pnr = ?";
        while (true) {
            int pnr = 100000 + random.nextInt(900000);
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setInt(1, pnr);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return pnr;
                }
            }
        }
    }

    // Lightweight JSON token extractors
    private static int extractInt(String json, String key) {
        String pattern = "\"" + key + "\":";
        int idx = json.indexOf(pattern);
        if (idx == -1) return 0;
        int start = idx + pattern.length();
        while (start < json.length() && (Character.isWhitespace(json.charAt(start)) || json.charAt(start) == '"')) {
            start++;
        }
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        try {
            return Integer.parseInt(json.substring(start, end).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static String extractString(String json, String key) {
        String pattern = "\"" + key + "\":";
        int idx = json.indexOf(pattern);
        if (idx == -1) return "";
        int start = idx + pattern.length();
        while (start < json.length() && (Character.isWhitespace(json.charAt(start)) || json.charAt(start) == '"')) {
            start++;
        }
        if (start >= json.length()) return "";
        int end = start;
        while (end < json.length() && json.charAt(end) != '"' && json.charAt(end) != ',' && json.charAt(end) != '}') {
            end++;
        }
        return json.substring(start, end).trim().replace("\"", "");
    }

    private static List<Map<String, String>> extractPassengerList(String json) {
        List<Map<String, String>> list = new ArrayList<>();
        int passIdx = json.indexOf("\"passengers\"");
        if (passIdx == -1) return list;
        int arrayStart = json.indexOf("[", passIdx);
        int arrayEnd = json.lastIndexOf("]");
        if (arrayStart == -1 || arrayEnd == -1 || arrayEnd <= arrayStart) return list;

        String content = json.substring(arrayStart + 1, arrayEnd);
        int objStart = -1;
        int depth = 0;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (c == '{') {
                if (depth == 0) objStart = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && objStart != -1) {
                    String obj = content.substring(objStart + 1, i);
                    Map<String, String> item = new HashMap<>();
                    item.put("seat_id", String.valueOf(extractInt(obj, "seat_id")));
                    item.put("seat_label", extractString(obj, "seat_label"));
                    item.put("name", extractString(obj, "name"));
                    item.put("email", extractString(obj, "email"));
                    item.put("phone_no", extractString(obj, "phone_no"));
                    item.put("gender", extractString(obj, "gender"));
                    list.add(item);
                    objStart = -1;
                }
            }
        }
        return list;
    }
}
