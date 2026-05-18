import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

public class FunctionalTest {

    private static final String BASE_URL = "http://localhost:8080";
    private static boolean anyFailed = false;

    public static void main(String[] args) {
        testStaticFile();
        testLoginSuccess();
        testLoginFailure();
        testDashboardSuccess();
        testDashboardMissingParams();
        testRegisterCapacityFailure();
        testRegisterPrerequisiteFailure();
        testRegisterSuccess();

        if (anyFailed) {
            System.out.println("\nOverall Result: FAIL");
            System.exit(1);
        } else {
            System.out.println("\nOverall Result: PASS");
            System.exit(0);
        }
    }

    private static void testStaticFile() {
        Response resp = sendRequest("GET", "/", null);
        if (resp.code == 200 && resp.body.contains("<!DOCTYPE html>")) {
            pass("Static File Handler");
        } else {
            fail("Static File Handler", "Expected 200 OK and HTML content, got " + resp.code);
        }
    }

    private static void testLoginSuccess() {
        String payload = "{\"username\":\"student1\", \"password\":\"pass123\"}";
        Response resp = sendRequest("POST", "/api/login", payload);
        if (resp.code == 200 && resp.body.contains("\"studentId\":1") && resp.body.contains("Alice")) {
            pass("User Login Success");
        } else {
            fail("User Login Success", "Expected 200 and student data, got " + resp.code + ": " + resp.body);
        }
    }

    private static void testLoginFailure() {
        String payload = "{\"username\":\"student1\", \"password\":\"wrongpass\"}";
        Response resp = sendRequest("POST", "/api/login", payload);
        if (resp.code == 401 && resp.body.contains("Invalid username")) {
            pass("User Login Failure (401)");
        } else {
            fail("User Login Failure (401)", "Expected 401 Unauthorized, got " + resp.code);
        }
    }

    private static void testDashboardSuccess() {
        Response resp = sendRequest("GET", "/api/dashboard?studentId=1", null);
        if (resp.code == 200 && resp.body.contains("Alice") && resp.body.contains("CS101") && resp.body.contains("available")) {
            pass("Student Dashboard Success");
        } else {
            fail("Student Dashboard Success", "Expected 200 and dashboard JSON, got " + resp.code);
        }
    }

    private static void testDashboardMissingParams() {
        Response resp = sendRequest("GET", "/api/dashboard", null);
        if (resp.code == 400) {
            pass("Student Dashboard Missing Params (400)");
        } else {
            fail("Student Dashboard Missing Params (400)", "Expected 400 Bad Request, got " + resp.code);
        }
    }

    private static void testRegisterCapacityFailure() {
        // CS101 is at capacity (50/50) in dummy data
        String payload = "{\"studentId\":2, \"courseId\":\"CS101\"}";
        Response resp = sendRequest("POST", "/api/register", payload);
        if (resp.code == 403 && (resp.body.toLowerCase().contains("full") || resp.body.toLowerCase().contains("capacity"))) {
            pass("Course Registration Capacity Failure");
        } else {
            fail("Course Registration Capacity Failure", "Expected 403 Forbidden (Full), got " + resp.code + ": " + resp.body);
        }
    }

    private static void testRegisterPrerequisiteFailure() {
        // Bob (ID 2) has completed ME101. CS102 requires CS101.
        String payload = "{\"studentId\":2, \"courseId\":\"CS102\"}";
        Response resp = sendRequest("POST", "/api/register", payload);
        if (resp.code == 403 && resp.body.toLowerCase().contains("prerequisite")) {
            pass("Course Registration Prerequisite Failure");
        } else {
            fail("Course Registration Prerequisite Failure", "Expected 403 Forbidden (Prereq), got " + resp.code + ": " + resp.body);
        }
    }

    private static void testRegisterSuccess() {
        // Alice (ID 1) has completed CS101. CS102 requires CS101 and is not full (25/40).
        String payload = "{\"studentId\":1, \"courseId\":\"CS102\"}";
        Response resp = sendRequest("POST", "/api/register", payload);
        // Note: This test assumes the student hasn't registered yet or DB is reset.
        if (resp.code == 200 && resp.body.contains("true")) {
            pass("Course Registration Success");
        } else {
            fail("Course Registration Success", "Expected 200 OK, got " + resp.code + ": " + resp.body);
        }
    }

    private static void pass(String testName) {
        System.out.println("PASS: " + testName);
    }

    private static void fail(String testName, String reason) {
        System.err.println("FAIL: " + testName + " - " + reason);
        anyFailed = true;
    }

    private static Response sendRequest(String method, String path, String body) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(BASE_URL + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(2000);

            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
            String responseBody = "";
            if (is != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    responseBody = reader.lines().collect(Collectors.joining("\n"));
                }
            }
            return new Response(code, responseBody);
        } catch (Exception e) {
            return new Response(-1, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static class Response {
        int code;
        String body;

        Response(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }
}
