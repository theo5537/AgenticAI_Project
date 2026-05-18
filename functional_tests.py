from google import genai
import re
import subprocess
import os

client = genai.Client(api_key="key")

RESULT_DIR = "Result"
JDBC_JAR = r'C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar'
JUNIT_JAR = r'C:\FullStackAgent\JAR\junit-platform-console-standalone-6.1.0-M1.jar'
GSON_JAR = r'C:\FullStackAgent\JAR\gson-2.10.1.jar'
CP = f'{JDBC_JAR};{JUNIT_JAR};{GSON_JAR}'

# ── Read generated Java and spec ───────────────────────────────────────────
with open(f"{RESULT_DIR}\\class_name.txt", "r") as f:
    class_name = f.read().strip()

java_file_path = f"{RESULT_DIR}\\{class_name}.java"
with open(java_file_path, "r") as f:
    java_code = f.read()

with open("proompt.txt", "r") as f:
    spec = f.read()

# ── Step 1: Extract API endpoint summary from Java code ───────────────────
print("Analyzing Java code to extract API endpoints...")
endpoint_prompt = f"""
You are an expert Java backend developer.

Below is the full source code of a Java REST API server:

{java_code}

Analyze the code and produce a structured summary of every REST API endpoint it exposes.
For each endpoint, include:
1. HTTP Method (GET, POST, PUT, DELETE, etc.)
2. URL path (e.g. /api/login)
3. Request body format (JSON fields, types, and whether required/optional)
4. Query parameters (if any)
5. Response format (JSON fields and types for success and error cases)
6. Any relevant notes (e.g. requires auth token, specific headers needed)

Format the output as plain text with clear sections per endpoint. Do not include any code — only a human-readable description of the API contract.
"""

endpoint_response = client.models.generate_content(
    model="gemini-3-flash-preview",
    contents=endpoint_prompt
)

api_summary = endpoint_response.text
with open(f"{RESULT_DIR}\\api_endpoints.txt", "w", encoding="utf-8") as f:
    f.write(api_summary)
print(f"Saved API endpoint summary to {RESULT_DIR}\\api_endpoints.txt")

# ── Step 2: Generate functional tests ─────────────────────────────────────
test_prompt = f"""
You are an expert Java developer writing black-box functional tests for a REST API.

Below is the full application specification:
{spec}

Below is a structured summary of all the API endpoints exposed by the server:
{api_summary}

Write a standalone Java class named FunctionalTest that:
1. Uses ONLY standard Java libraries (java.net.HttpURLConnection, java.io, etc.) — no external dependencies.
2. Assumes the Java server is already running on http://localhost:8080.
3. Tests each REST endpoint mentioned in the spec and the API summary.
4. For each test, prints "PASS: <test name>" on success or "FAIL: <test name> - <reason>" on failure.
5. At the end, calls System.exit(1) if any test failed, System.exit(0) if all passed.
6. Has a public static void main(String[] args) entry point.
7. Include realistic test data that matches the dummy data that would be inserted by the SQL script.

Only output the Java code block, no explanations.
"""

print("Generating functional tests...")
response = client.models.generate_content(
    model="gemini-3-flash-preview",
    contents=test_prompt
)

match = re.search(r"```\s*java\s*(.*?)```", response.text, re.DOTALL)
if not match:
    print("Failed to extract Java code from response.")
    with open(f"{RESULT_DIR}\\response.txt", "w", encoding="utf-8") as f:
        f.write(response.text)
    exit(1)

test_code = match.group(1)
test_file = f"{RESULT_DIR}\\FunctionalTest.java"
with open(test_file, "w", encoding="utf-8") as f:
    f.write(test_code)
print(f"Saved functional tests to {test_file}")

# ── Step 3: Compile functional tests ──────────────────────────────────────
print("Compiling FunctionalTest.java...")
compile_result = subprocess.run(
    ['javac', '--release', '8', 'FunctionalTest.java'],
    capture_output=True, shell=True, text=True,
    cwd=RESULT_DIR
)

if compile_result.returncode != 0:
    print("Compilation failed:")
    print(compile_result.stderr)
    exit(1)

print("Functional test compilation successful.")
print("\nTo run the functional tests:")
print(f"  1. Make sure MySQL is running and the database is set up (see {RESULT_DIR}\\db.sql)")
print(f"  2. Start the Java server: cd {RESULT_DIR} && java -cp .;{JDBC_JAR};{GSON_JAR} {class_name}")
print(f"  3. In another terminal: cd {RESULT_DIR} && java FunctionalTest")
print("\nOnce the server is verified, run unit_test.py for unit tests.")