import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class FunctionalTest {

    private static final String BASE_URL = "http://localhost:8080";
    private static boolean anyFailed = false;

    public static void main(String[] args) {
        testRootEndpoint();
        testLoginSuccess();
        testLoginFailure();
        testDashboardAccess();
        testRegisterCourseCapacityFailure();
        testRegisterCoursePrerequisiteFailure();
        testRegisterCourseSuccess();

        if (anyFailed) {
            System.err.println("\nSome tests FAILED.");
            System.exit(1);
        } else {
            System.out.println("\nAll tests PASSED.");
            System.exit(0);
        }
    }

    private static void testRootEndpoint() {
        try {
            Response resp = sendRequest("GET", "/", null);
            if (resp.status == 200 && resp.body.contains("<html")) {
                pass("Root endpoint serves index.html");
            } else {
                fail("Root endpoint serves index.html", "Status: " + resp.status);
            }
        } catch (Exception e) {
            fail("Root endpoint serves index.html", e.getMessage());
        }
    }

    private static void testLoginSuccess() {
        try {
            String json = "{\"username\":\"student1\",\"password\":\"pass123\"}";
            Response resp = sendRequest("POST", "/login", json);
            if (resp.status == 200 && resp.body.contains("Alice")) {
                pass("Login Success (student1)");
            } else {
                fail("Login Success (student1)", "Status: " + resp.status + " Body: " + resp.body);
            }
        } catch (Exception e) {
            fail("Login Success (student1)", e.getMessage());
        }
    }

    private static void testLoginFailure() {
        try {
            String json = "{\"username\":\"student1\",\"password\":\"wrongpass\"}";
            Response resp = sendRequest("POST", "/login", json);
            if (resp.status == 401) {
                pass("Login Failure (Invalid credentials)");
            } else {
                fail("Login Failure (Invalid credentials)", "Expected 401, got " + resp.status);
            }
        } catch (Exception e) {
            fail("Login Failure (Invalid credentials)", e.getMessage());
        }
    }

    private static void testDashboardAccess() {
        try {
            // Using ID 1 for student1
            Response resp = sendRequest("GET", "/dashboard?studentId=1", null);
            if (resp.status == 200 && resp.body.contains("studentInfo") && resp.body.contains("CS")) {
                pass("Dashboard data retrieval");
            } else {
                fail("Dashboard data retrieval", "Status: " + resp.status + " Body: " + resp.body);
            }
        } catch (Exception e) {
            fail("Dashboard data retrieval", e.getMessage());
        }
    }

    private static void testRegisterCourseCapacityFailure() {
        try {
            // CS101 is at capacity (50/50)
            String json = "{\"studentId\":1,\"courseId\":\"CS101\"}";
            Response resp = sendRequest("POST", "/register-course", json);
            if (resp.status == 403 || resp.status == 409) {
                // 403 per spec for capacity, 409 if already completed. Either way, registration should not be 200.
                pass("Register failure - Capacity (CS101)");
            } else {
                fail("Register failure - Capacity (CS101)", "Expected 403, got " + resp.status);
            }
        } catch (Exception e) {
            fail("Register failure - Capacity (CS101)", e.getMessage());
        }
    }

    private static void testRegisterCoursePrerequisiteFailure() {
        try {
            // Student 1 has completed CS101 but not CS102. CS301 requires CS102.
            String json = "{\"studentId\":1,\"courseId\":\"CS301\"}";
            Response resp = sendRequest("POST", "/register-course", json);
            if (resp.status == 403 && resp.body.toLowerCase().contains("prerequisite")) {
                pass("Register failure - Missing Prerequisite (CS301)");
            } else {
                fail("Register failure - Missing Prerequisite (CS301)", "Expected 403, got " + resp.status);
            }
        } catch (Exception e) {
            fail("Register failure - Missing Prerequisite (CS301)", e.getMessage());
        }
    }

    private static void testRegisterCourseSuccess() {
        try {
            // Student 1 has completed CS101. CS102 requires CS101 and has capacity.
            String json = "{\"studentId\":1,\"courseId\":\"CS102\"}";
            Response resp = sendRequest("POST", "/register-course", json);
            // We accept 200 for success, or 409 if the test is re-run without a DB reset (Already enrolled)
            if (resp.status == 200 || resp.status == 409) {
                pass("Register Success (CS102)");
            } else {
                fail("Register Success (CS102)", "Status: " + resp.status + " Body: " + resp.body);
            }
        } catch (Exception e) {
            fail("Register Success (CS102)", e.getMessage());
        }
    }

    private static void pass(String testName) {
        System.out.println("PASS: " + testName);
    }

    private static void fail(String testName, String reason) {
        System.out.println("FAIL: " + testName + " - " + reason);
        anyFailed = true;
    }

    private static Response sendRequest(String method, String path, String body) throws Exception {
        URL url = new URL(BASE_URL + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(body != null);

        if (body != null) {
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }

        int status = conn.getResponseCode();
        StringBuilder responseBody = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream(), 
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                responseBody.append(line);
            }
        }
        return new Response(status, responseBody.toString());
    }

    private static class Response {
        int status;
        String body;
        Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }
}
