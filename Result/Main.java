import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/coursereg?allowPublicKeyRetrieval=true&useSSL=false";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "password";
    private static final Gson gson = new Gson();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/dashboard", new DashboardHandler());
        server.createContext("/api/register", new RegisterHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("Server started on port 8080");
    }

    // --- Core Logic Methods (Public Static for Testing) ---

    public static String getCourseType(String studentBranch, String courseDept) {
        if (studentBranch != null && studentBranch.equalsIgnoreCase(courseDept)) {
            return "DEL";
        }
        return "OPEL";
    }

    public static boolean checkCapacity(int capacity, int enrolled) {
        return enrolled < capacity;
    }

    public static boolean checkCredits(int currentCredits, int newCourseCredits) {
        return (currentCredits + newCourseCredits) <= 18;
    }

    public static List<String> getMissingPrerequisites(String prereqString, List<String> completedCourses) {
        List<String> missing = new ArrayList<>();
        if (prereqString == null || prereqString.trim().isEmpty() || prereqString.equalsIgnoreCase("none")) {
            return missing;
        }
        String[] prereqs = prereqString.split(",");
        for (String p : prereqs) {
            if (!completedCourses.contains(p.trim())) {
                missing.add(p.trim());
            }
        }
        return missing;
    }

    // --- Utility Methods ---

    private static void setCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    // --- Handlers ---

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            setCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            try {
                byte[] fileBytes = Files.readAllBytes(Paths.get("index.html"));
                exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, fileBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(fileBytes);
                os.close();
            } catch (IOException e) {
                sendResponse(exchange, 404, "index.html not found");
            }
        }
    }

    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            setCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                try {
                    Map<String, Object> reqBody = gson.fromJson(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8), Map.class);
                    String username = (String) reqBody.get("username");
                    String password = (String) reqBody.get("password");

                    try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                         PreparedStatement stmt = conn.prepareStatement("SELECT id, name, branch FROM students WHERE username = ? AND password = ?")) {
                        stmt.setString(1, username);
                        stmt.setString(2, password);
                        ResultSet rs = stmt.executeQuery();

                        if (rs.next()) {
                            Map<String, Object> response = new HashMap<>();
                            response.put("studentId", rs.getInt("id"));
                            response.put("name", rs.getString("name"));
                            response.put("branch", rs.getString("branch"));
                            sendResponse(exchange, 200, gson.toJson(response));
                        } else {
                            sendResponse(exchange, 401, "{\"error\":\"Invalid username or password\"}");
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, 500, "{\"error\":\"Internal Server Error\"}");
                }
            }
        }
    }

    static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            setCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                if (query == null || !query.contains("studentId=")) {
                    sendResponse(exchange, 400, "{\"error\":\"Missing studentId\"}");
                    return;
                }
                int studentId = Integer.parseInt(query.split("studentId=")[1]);

                try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                    
                    String studentName = "";
                    String studentBranch = "";
                    try (PreparedStatement stmt = conn.prepareStatement("SELECT name, branch FROM students WHERE id = ?")) {
                        stmt.setInt(1, studentId);
                        ResultSet rs = stmt.executeQuery();
                        if (rs.next()) {
                            studentName = rs.getString("name");
                            studentBranch = rs.getString("branch");
                        }
                    }

                    List<Map<String, Object>> completed = new ArrayList<>();
                    List<Map<String, Object>> enrolled = new ArrayList<>();
                    try (PreparedStatement stmt = conn.prepareStatement("SELECT c.id, c.title, c.credits, sc.status FROM student_courses sc JOIN courses c ON sc.course_id = c.id WHERE sc.student_id = ?")) {
                        stmt.setInt(1, studentId);
                        ResultSet rs = stmt.executeQuery();
                        while (rs.next()) {
                            Map<String, Object> c = new HashMap<>();
                            c.put("id", rs.getString("id"));
                            c.put("title", rs.getString("title"));
                            c.put("credits", rs.getInt("credits"));
                            if ("completed".equals(rs.getString("status"))) {
                                completed.add(c);
                            } else {
                                enrolled.add(c);
                            }
                        }
                    }

                    List<Map<String, Object>> available = new ArrayList<>();
                    try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM courses WHERE id NOT IN (SELECT course_id FROM student_courses WHERE student_id = ?)")) {
                        stmt.setInt(1, studentId);
                        ResultSet rs = stmt.executeQuery();
                        while (rs.next()) {
                            Map<String, Object> c = new HashMap<>();
                            c.put("id", rs.getString("id"));
                            c.put("title", rs.getString("title"));
                            c.put("department", rs.getString("department"));
                            c.put("credits", rs.getInt("credits"));
                            c.put("capacity", rs.getInt("capacity"));
                            c.put("enrolled", rs.getInt("enrolled"));
                            c.put("professor", rs.getString("professor"));
                            c.put("instructors", rs.getString("instructors"));
                            c.put("prerequisites", rs.getString("prerequisites"));
                            c.put("type", getCourseType(studentBranch, rs.getString("department")));
                            available.add(c);
                        }
                    }

                    Map<String, Object> response = new HashMap<>();
                    response.put("studentName", studentName);
                    response.put("studentBranch", studentBranch);
                    response.put("completed", completed);
                    response.put("enrolled", enrolled);
                    response.put("available", available);
                    
                    sendResponse(exchange, 200, gson.toJson(response));
                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, 500, "{\"error\":\"Internal Server Error\"}");
                }
            }
        }
    }

    static class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            setCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                try {
                    Map<String, Object> reqBody = gson.fromJson(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8), Map.class);
                    int studentId = ((Number) reqBody.get("studentId")).intValue();
                    String courseId = (String) reqBody.get("courseId");

                    try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                        
                        int capacity = 0, enrolled = 0, credits = 0;
                        String prereqs = "";
                        try (PreparedStatement stmt = conn.prepareStatement("SELECT capacity, enrolled, credits, prerequisites FROM courses WHERE id = ?")) {
                            stmt.setString(1, courseId);
                            ResultSet rs = stmt.executeQuery();
                            if (rs.next()) {
                                capacity = rs.getInt("capacity");
                                enrolled = rs.getInt("enrolled");
                                credits = rs.getInt("credits");
                                prereqs = rs.getString("prerequisites");
                            } else {
                                sendResponse(exchange, 404, "{\"error\":\"Course not found\"}");
                                return;
                            }
                        }

                        if (!checkCapacity(capacity, enrolled)) {
                            sendResponse(exchange, 403, "{\"error\":\"Course is full\"}");
                            return;
                        }

                        List<String> completedList = new ArrayList<>();
                        try (PreparedStatement stmt = conn.prepareStatement("SELECT course_id FROM student_courses WHERE student_id = ? AND status = 'completed'")) {
                            stmt.setInt(1, studentId);
                            ResultSet rs = stmt.executeQuery();
                            while (rs.next()) {
                                completedList.add(rs.getString("course_id"));
                            }
                        }

                        List<String> missingPrereqs = getMissingPrerequisites(prereqs, completedList);
                        if (!missingPrereqs.isEmpty()) {
                            sendResponse(exchange, 403, "{\"error\":\"Missing prerequisites: " + String.join(", ", missingPrereqs) + "\"}");
                            return;
                        }

                        int currentEnrolledCredits = 0;
                        try (PreparedStatement stmt = conn.prepareStatement("SELECT SUM(c.credits) AS total_credits FROM courses c JOIN student_courses sc ON c.id = sc.course_id WHERE sc.student_id = ? AND sc.status = 'enrolled'")) {
                            stmt.setInt(1, studentId);
                            ResultSet rs = stmt.executeQuery();
                            if (rs.next()) {
                                currentEnrolledCredits = rs.getInt("total_credits");
                            }
                        }

                        if (!checkCredits(currentEnrolledCredits, credits)) {
                            sendResponse(exchange, 403, "{\"error\":\"Credit limit of 18 exceeded\"}");
                            return;
                        }

                        conn.setAutoCommit(false);
                        try (PreparedStatement insertStmt = conn.prepareStatement("INSERT INTO student_courses (student_id, course_id, status) VALUES (?, ?, 'enrolled')");
                             PreparedStatement updateStmt = conn.prepareStatement("UPDATE courses SET enrolled = enrolled + 1 WHERE id = ?")) {
                            
                            insertStmt.setInt(1, studentId);
                            insertStmt.setString(2, courseId);
                            insertStmt.executeUpdate();

                            updateStmt.setString(1, courseId);
                            updateStmt.executeUpdate();

                            conn.commit();
                            sendResponse(exchange, 200, "{\"success\":true}");
                        } catch (SQLException e) {
                            conn.rollback();
                            throw e;
                        } finally {
                            conn.setAutoCommit(true);
                        }

                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, 500, "{\"error\":\"Internal Server Error\"}");
                }
            }
        }
    }
}
