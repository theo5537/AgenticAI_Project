import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Main {

    private static final int PORT = 8080;
    // Ensure this DB_URL matches the database name in the SQL setup script
    private static final String DB_URL = "jdbc:mysql://localhost:3306/coursedb";
    private static final String DB_USER = "root"; // Replace with your MySQL username
    private static final String DB_PASS = "password"; // Replace with your MySQL password

    private static final Gson gson = new Gson();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/", new RootHandler());
        server.createContext("/login", new LoginHandler());
        server.createContext("/dashboard", new DashboardHandler());
        server.createContext("/register-course", new RegisterCourseHandler());

        server.setExecutor(null); // Creates a default executor
        server.start();

        System.out.println("Server started on port " + PORT);
    }

    // --- Static Utility Methods for Logic & Testing ---

    /**
     * Determines if a course is Departmental Elective (DEL) or Open Elective (OPEL).
     *
     * @param studentBranch The branch of the student.
     * @param courseDept    The department of the course.
     * @return "DEL" if departments match, "OPEL" otherwise.
     */
    public static String getCourseType(String studentBranch, String courseDept) {
        if (studentBranch != null && courseDept != null && studentBranch.equalsIgnoreCase(courseDept)) {
            return "DEL";
        }
        return "OPEL";
    }

    /**
     * Checks if a course has capacity for more students.
     *
     * @param currentEnrolled Current number of students enrolled.
     * @param capacity        Maximum capacity of the course.
     * @return Null if capacity is available, otherwise an error message string.
     */
    public static String checkCapacity(int currentEnrolled, int capacity) {
        if (currentEnrolled >= capacity) {
            return "Course is full.";
        }
        return null;
    }

    /**
     * Checks if a student meets all prerequisites for a course.
     *
     * @param coursePrerequisites   Comma-separated string of required prerequisites (e.g., "CS101,CS102" or "none").
     * @param studentCompletedCourses A set of course IDs the student has completed.
     * @return Null if all prerequisites are met, otherwise a comma-separated string of missing prerequisites.
     */
    public static String checkPrerequisites(String coursePrerequisites, Set<String> studentCompletedCourses) {
        if (coursePrerequisites == null || coursePrerequisites.trim().isEmpty() || "none".equalsIgnoreCase(coursePrerequisites.trim())) {
            return null; // No prerequisites, or "none" explicitly stated
        }

        String[] requiredPrereqsArray = coursePrerequisites.split(",");
        List<String> missingPrereqs = new ArrayList<String>();

        for (String prereq : requiredPrereqsArray) {
            String trimmedPrereq = prereq.trim();
            if (!trimmedPrereq.isEmpty() && !studentCompletedCourses.contains(trimmedPrereq)) {
                missingPrereqs.add(trimmedPrereq);
            }
        }

        if (missingPrereqs.isEmpty()) {
            return null;
        } else {
            return "Missing prerequisites: " + String.join(", ", missingPrereqs);
        }
    }

    /**
     * Checks if adding a course would exceed the student's credit limit.
     *
     * @param studentCurrentEnrolledCredits Total credits of courses the student is currently enrolled in.
     * @param courseCredits               Credits of the course to be added.
     * @param maxCreditLimit              The maximum allowed credit limit for the student.
     * @return Null if credit limit is not exceeded, otherwise an error message string.
     */
    public static String checkCreditLimit(int studentCurrentEnrolledCredits, int courseCredits, int maxCreditLimit) {
        if ((studentCurrentEnrolledCredits + courseCredits) > maxCreditLimit) {
            return "Adding this course would exceed your credit limit of " + maxCreditLimit + ". Current enrolled credits: " + studentCurrentEnrolledCredits + ", Course credits: " + courseCredits;
        }
        return null;
    }

    // --- CORS Helper ---
    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.getResponseHeaders().add("Access-Control-Max-Age", "3600"); // 1 hour
    }

    // --- Response Helper ---
    private static void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.sendResponseHeaders(statusCode, response.length());
        OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }

    // --- OPTIONS Handler ---
    private static void handleOptions(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        exchange.sendResponseHeaders(204, -1); // 204 No Content for OPTIONS preflight
        exchange.close();
    }

    // --- Http Handlers ---

    static class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange); // Always add CORS headers

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleOptions(exchange);
                return;
            }

            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                try {
                    // Crucial constraint: Read index.html directly from current directory
                    byte[] fileBytes = Files.readAllBytes(Paths.get("index.html"));
                    exchange.getResponseHeaders().set("Content-Type", "text/html");
                    exchange.sendResponseHeaders(200, fileBytes.length);
                    OutputStream os = exchange.getResponseBody();
                    os.write(fileBytes);
                    os.close();
                } catch (IOException e) {
                    System.err.println("Error serving index.html: " + e.getMessage());
                    sendResponse(exchange, 500, "Error loading index.html: " + e.getMessage());
                }
            } else {
                sendResponse(exchange, 405, "Method Not Allowed");
            }
        }
    }

    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleOptions(exchange);
                return;
            }

            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "utf-8");
                BufferedReader br = new BufferedReader(isr);
                String body = br.readLine();
                br.close();

                Map<String, Object> request = gson.fromJson(body, new TypeToken<Map<String, Object>>() {}.getType());
                String username = (String) request.get("username");
                String password = (String) request.get("password");

                int studentId = -1;
                String fullName = null;
                String branch = null;

                try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                     PreparedStatement pstmt = conn.prepareStatement("SELECT student_id, full_name, branch FROM students WHERE username = ? AND password = ?")) {

                    pstmt.setString(1, username);
                    pstmt.setString(2, password);

                    ResultSet rs = pstmt.executeQuery();
                    if (rs.next()) {
                        studentId = rs.getInt("student_id");
                        fullName = rs.getString("full_name");
                        branch = rs.getString("branch");
                    }
                    rs.close();

                } catch (SQLException e) {
                    System.err.println("Database error during login: " + e.getMessage());
                    sendResponse(exchange, 500, "{\"error\": \"Database error during login: " + e.getMessage() + "\"}");
                    return;
                }

                if (studentId != -1) {
                    Map<String, Object> response = new HashMap<String, Object>();
                    response.put("studentId", studentId);
                    response.put("username", username);
                    response.put("fullName", fullName);
                    response.put("branch", branch);
                    sendResponse(exchange, 200, gson.toJson(response));
                } else {
                    sendResponse(exchange, 401, "{\"error\": \"Invalid username or password\"}");
                }
            } else {
                sendResponse(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
            }
        }
    }

    static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleOptions(exchange);
                return;
            }

            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> queryParams = new HashMap<String, String>();
                String query = exchange.getRequestURI().getQuery();
                if (query != null) {
                    for (String param : query.split("&")) {
                        int eq = param.indexOf("=");
                        if (eq > 0) {
                            queryParams.put(param.substring(0, eq), param.substring(eq + 1));
                        }
                    }
                }
                
                String studentIdStr = queryParams.get("studentId");
                if (studentIdStr == null) {
                    sendResponse(exchange, 400, "{\"error\": \"studentId is required\"}");
                    return;
                }
                int studentId;
                try {
                    studentId = Integer.parseInt(studentIdStr);
                } catch (NumberFormatException e) {
                    sendResponse(exchange, 400, "{\"error\": \"Invalid studentId format\"}");
                    return;
                }

                Map<String, Object> dashboardData = new HashMap<String, Object>();

                Connection conn = null; // Declare conn outside try-with-resources for finally block
                try {
                    conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);

                    // 1. Get student info
                    String studentBranch = null;
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT full_name, branch FROM students WHERE student_id = ?")) {
                        pstmt.setInt(1, studentId);
                        ResultSet rs = pstmt.executeQuery();
                        if (rs.next()) {
                            Map<String, String> studentInfo = new HashMap<String, String>();
                            studentInfo.put("fullName", rs.getString("full_name"));
                            studentBranch = rs.getString("branch");
                            studentInfo.put("branch", studentBranch);
                            dashboardData.put("studentInfo", studentInfo);
                        } else {
                            sendResponse(exchange, 404, "{\"error\": \"Student not found\"}");
                            return;
                        }
                        rs.close();
                    }

                    // 2. Get all courses
                    Map<String, Map<String, Object>> allCoursesMap = new HashMap<String, Map<String, Object>>();
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM courses")) {
                        ResultSet rs = pstmt.executeQuery();
                        while (rs.next()) {
                            Map<String, Object> course = new HashMap<String, Object>();
                            String courseId = rs.getString("course_id");
                            course.put("courseId", courseId);
                            course.put("title", rs.getString("title"));
                            String department = rs.getString("department");
                            course.put("department", department);
                            course.put("credits", rs.getInt("credits"));
                            course.put("capacity", rs.getInt("capacity"));
                            course.put("currentEnrolled", rs.getInt("current_enrolled"));
                            course.put("professor", rs.getString("professor"));
                            course.put("instructors", rs.getString("instructors"));
                            course.put("prerequisites", rs.getString("prerequisites"));
                            course.put("type", getCourseType(studentBranch, department)); // Apply DEL/OPEL logic
                            allCoursesMap.put(courseId, course);
                        }
                        rs.close();
                    }

                    List<Map<String, Object>> completedCourses = new ArrayList<Map<String, Object>>();
                    List<Map<String, Object>> enrolledCourses = new ArrayList<Map<String, Object>>();
                    List<Map<String, Object>> availableCourses = new ArrayList<Map<String, Object>>();

                    Set<String> studentCourseIds = new HashSet<String>(); // To track courses student has completed/enrolled

                    // 3. Get student's completed and enrolled courses
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT course_id, status FROM student_courses WHERE student_id = ?")) {
                        pstmt.setInt(1, studentId);
                        ResultSet rs = pstmt.executeQuery();
                        while (rs.next()) {
                            String courseId = rs.getString("course_id");
                            String status = rs.getString("status");
                            studentCourseIds.add(courseId); 

                            Map<String, Object> course = allCoursesMap.get(courseId);
                            if (course != null) { // Only add if course exists in the master list
                                if ("completed".equalsIgnoreCase(status)) {
                                    completedCourses.add(course);
                                } else if ("enrolled".equalsIgnoreCase(status)) {
                                    enrolledCourses.add(course);
                                }
                            }
                        }
                        rs.close();
                    }

                    // 4. Determine available courses (those not in studentCourseIds)
                    for (Map<String, Object> course : allCoursesMap.values()) {
                        String courseId = (String) course.get("courseId");
                        if (!studentCourseIds.contains(courseId)) {
                            availableCourses.add(course);
                        }
                    }

                    dashboardData.put("completedCourses", completedCourses);
                    dashboardData.put("enrolledCourses", enrolledCourses);
                    dashboardData.put("availableCourses", availableCourses);

                    sendResponse(exchange, 200, gson.toJson(dashboardData));

                } catch (SQLException e) {
                    System.err.println("Database error during dashboard fetch: " + e.getMessage());
                    sendResponse(exchange, 500, "{\"error\": \"Database error during dashboard fetch: " + e.getMessage() + "\"}");
                } catch (Exception e) {
                    System.err.println("Error processing dashboard: " + e.getMessage());
                    sendResponse(exchange, 500, "{\"error\": \"Server error during dashboard fetch: " + e.getMessage() + "\"}");
                } finally {
                    if (conn != null) {
                        try { conn.close(); } catch (SQLException e) { System.err.println("Error closing connection: " + e.getMessage()); }
                    }
                }
            } else {
                sendResponse(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
            }
        }
    }

    static class RegisterCourseHandler implements HttpHandler {
        private static final int MAX_CREDIT_LIMIT = 18;

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleOptions(exchange);
                return;
            }

            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "utf-8");
                BufferedReader br = new BufferedReader(isr);
                String body = br.readLine();
                br.close();

                Map<String, Object> request = gson.fromJson(body, new TypeToken<Map<String, Object>>() {}.getType());
                
                // Crucial constraint: Gson defaults numbers to Double. Cast to Number first.
                int studentId = ((Number) request.get("studentId")).intValue();
                String courseId = (String) request.get("courseId");

                Connection conn = null; // Declare conn outside try-with-resources for rollback
                try {
                    conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                    conn.setAutoCommit(false); // Start transaction

                    // Fetch course details
                    int capacity;
                    int currentEnrolled;
                    String prerequisites;
                    int courseCredits;
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT capacity, current_enrolled, prerequisites, credits FROM courses WHERE course_id = ?")) {
                        pstmt.setString(1, courseId);
                        ResultSet rs = pstmt.executeQuery();
                        if (!rs.next()) {
                            conn.rollback();
                            sendResponse(exchange, 404, "{\"error\": \"Course not found\"}");
                            return;
                        }
                        capacity = rs.getInt("capacity");
                        currentEnrolled = rs.getInt("current_enrolled");
                        prerequisites = rs.getString("prerequisites");
                        courseCredits = rs.getInt("credits");
                        rs.close();
                    }

                    // 1. Check if already enrolled or completed (THIS MUST BE FIRST)
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT COUNT(*) FROM student_courses WHERE student_id = ? AND course_id = ?")) {
                        pstmt.setInt(1, studentId);
                        pstmt.setString(2, courseId);
                        ResultSet rs = pstmt.executeQuery();
                        if (rs.next() && rs.getInt(1) > 0) {
                            conn.rollback();
                            sendResponse(exchange, 409, "{\"error\": \"You are already enrolled in or have completed this course.\"}");
                            return;
                        }
                        rs.close();
                    }

                    // 2. Capacity Check
                    String capacityError = checkCapacity(currentEnrolled, capacity);
                    if (capacityError != null) {
                        conn.rollback();
                        sendResponse(exchange, 403, "{\"error\": \"" + capacityError + "\"}");
                        return;
                    }

                    // 3. Get student's completed courses
                    Set<String> studentCompletedCourses = new HashSet<String>();
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT course_id FROM student_courses WHERE student_id = ? AND status = 'completed'")) {
                        pstmt.setInt(1, studentId);
                        ResultSet rs = pstmt.executeQuery();
                        while (rs.next()) {
                            studentCompletedCourses.add(rs.getString("course_id"));
                        }
                        rs.close();
                    }

                    // 4. Prerequisite Check
                    String prereqError = checkPrerequisites(prerequisites, studentCompletedCourses);
                    if (prereqError != null) {
                        conn.rollback();
                        sendResponse(exchange, 403, "{\"error\": \"" + prereqError + "\"}");
                        return;
                    }

                    // 5. Get student's currently enrolled credits
                    int studentCurrentEnrolledCredits = 0;
                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT SUM(c.credits) AS total_credits FROM student_courses sc JOIN courses c ON sc.course_id = c.course_id WHERE sc.student_id = ? AND sc.status = 'enrolled'")) {
                        pstmt.setInt(1, studentId);
                        ResultSet rs = pstmt.executeQuery();
                        if (rs.next()) {
                            studentCurrentEnrolledCredits = rs.getInt("total_credits");
                        }
                        rs.close();
                    }

                    // 6. Credit Limit Check
                    String creditLimitError = checkCreditLimit(studentCurrentEnrolledCredits, courseCredits, MAX_CREDIT_LIMIT);
                    if (creditLimitError != null) {
                        conn.rollback();
                        sendResponse(exchange, 403, "{\"error\": \"" + creditLimitError + "\"}");
                        return;
                    }

                    // All validations passed, proceed with registration
                    // Increment current_enrolled in courses table
                    try (PreparedStatement pstmt = conn.prepareStatement("UPDATE courses SET current_enrolled = current_enrolled + 1 WHERE course_id = ?")) {
                        pstmt.setString(1, courseId);
                        pstmt.executeUpdate();
                    }

                    // Insert into student_courses table
                    try (PreparedStatement pstmt = conn.prepareStatement("INSERT INTO student_courses (student_id, course_id, status) VALUES (?, ?, 'enrolled')")) {
                        pstmt.setInt(1, studentId);
                        pstmt.setString(2, courseId);
                        pstmt.executeUpdate();
                    }

                    conn.commit(); // Commit transaction
                    sendResponse(exchange, 200, "{\"message\": \"Course registered successfully\"}");

                } catch (SQLException e) {
                    System.err.println("Database error during course registration: " + e.getMessage());
                    try { if (conn != null) conn.rollback(); } catch (SQLException rbex) { System.err.println("Rollback failed: " + rbex.getMessage()); }
                    sendResponse(exchange, 500, "{\"error\": \"Database error during registration: " + e.getMessage() + "\"}");
                } catch (Exception e) {
                    System.err.println("Error processing course registration: " + e.getMessage());
                    try { if (conn != null) conn.rollback(); } catch (SQLException rbex) { System.err.println("Rollback failed: " + rbex.getMessage()); }
                    sendResponse(exchange, 500, "{\"error\": \"Server error during registration: " + e.getMessage() + "\"}");
                } finally {
                    if (conn != null) {
                        try { conn.setAutoCommit(true); conn.close(); } catch (SQLException e) { System.err.println("Error closing connection: " + e.getMessage()); }
                    }
                }
            } else {
                sendResponse(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
            }
        }
    }
}
