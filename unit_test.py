from google import genai
import re
import subprocess

client = genai.Client(api_key="key")

JDBC_JAR = r'C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar'
JUNIT_JAR = r'C:\FullStackAgent\JAR\junit-platform-console-standalone-6.1.0-M1.jar'
GSON_JAR = r'C:\FullStackAgent\JAR\gson-2.10.1.jar'
CP = f'{JDBC_JAR};{JUNIT_JAR};{GSON_JAR}'
RESULT_DIR = "Result"

def compile_test(test_code, test_class_name):
    with open(f"{RESULT_DIR}\\{test_class_name}.java", "w") as f:
        f.write(test_code)
    return subprocess.run(
        ['javac', '--release', '8',
         '-cp', f'{RESULT_DIR};{CP}',
         f'{RESULT_DIR}\\{test_class_name}.java'],
        capture_output=True, shell=True, text=True
    )

def run_tests(test_class_name):
    return subprocess.run(
        ['java', '-jar', JUNIT_JAR,
         'execute',
         '--class-path', f'{RESULT_DIR};{CP}',
         '--select-class', test_class_name],
        capture_output=True, shell=True, text=True
    )

def solve_error(error_trace, code):
    print("Encountered Bug. Debugging....")
    solving_prompt = f"""
    You are an expert debugger. Fix the error in the attached code.
    Only return the complete fixed code, no explanation.
    Error trace: {error_trace}
    """
    response = client.models.generate_content(
        model='gemini-3-flash-preview',
        contents=[solving_prompt, code]
    )
    match = re.search(r"```\s*java\s*(.*?)```", response.text, re.DOTALL)
    if match:
        return match.group(1)
    print("Warning: No Java code block found in debug response, using raw response.")
    return response.text.strip()

def fix_test(failure_output, test_code, main_code):
    print("Fixing failing tests....")
    fixing_prompt = f"""
    You are an expert Java developer. The following JUnit 5 test class has failing tests.
    Fix the test class so all tests pass. Only return the complete fixed test class, no explanation.
    The main class code is also attached for reference.
    Test failure output:
    {failure_output}
    """
    response = client.models.generate_content(
        model='gemini-3-flash-preview',
        contents=[fixing_prompt, test_code, main_code]
    )
    match = re.search(r"```\s*java\s*(.*?)```", response.text, re.DOTALL)
    if match:
        return match.group(1)
    print("Warning: No Java code block found in fix response, using raw response.")
    return response.text.strip()

# ── Read generated Java ────────────────────────────────────────────────────
with open(f"{RESULT_DIR}\\class_name.txt", "r") as f:
    class_name = f.read().strip()

with open(f"{RESULT_DIR}\\{class_name}.java", "r") as f:
    java_code = f.read()

with open("proompt.txt", "r") as f:
    spec = f.read()

# ── Generate unit tests ────────────────────────────────────────────────────
print("Generating unit tests...")
unit_test_prompt = f"""
You are an expert Java developer. Write a JUnit 5 test class for the following Java server code.
Write atleast 10 JUnit tests. Name the test class exactly "MainTest".
Application spec for context:
{spec}

Only output the Java code block, no explanations.
"""

api_response = client.models.generate_content(
    model='gemini-3-flash-preview',
    contents=[unit_test_prompt, java_code]
)

match = re.search(r"```\s*java\s*(.*?)```", api_response.text, re.DOTALL)
if match:
    test_code = match.group(1)
else:
    print("Warning: No Java code block found in unit test response, using raw response.")
    test_code = api_response.text.strip()

test_class_names = re.findall(r"\b(?:public\s+)?class\s+(\w+)", test_code)
if not test_class_names:
    print("No class found in unit test code.")
    exit(1)

test_class_name = test_class_names[-1]

# ── Compile unit tests with self-healing ──────────────────────────────────
test_compile_result = compile_test(test_code, test_class_name)

max_retries = 3
attempt = 0
while test_compile_result.returncode != 0:
    if attempt >= max_retries:
        with open(f"{RESULT_DIR}\\error_log.txt", "w", encoding="utf-8") as f:
            f.write(f"{test_class_name}.java failed to compile after {max_retries} attempts.\n\nFinal error:\n{test_compile_result.stderr}")
        print(f"Failed to compile {test_class_name}.java after {max_retries} attempts.")
        exit(1)
    print(f"Attempt {attempt + 1} of {max_retries} to fix {test_class_name}.java...")
    test_code = solve_error(test_compile_result.stderr, test_code)
    test_compile_result = compile_test(test_code, test_class_name)
    attempt += 1

print(f"{test_class_name}.java compiled successfully. Running tests...")

# ── Run unit tests with self-healing ──────────────────────────────────────
test_run_result = run_tests(test_class_name)
print(test_run_result.stdout)

max_retries = 3
attempt = 0
while test_run_result.returncode != 0:
    if attempt >= max_retries:
        with open(f"{RESULT_DIR}\\error_log.txt", "w", encoding="utf-8") as f:
            f.write(f"Tests still failing after {max_retries} attempts.\n\nFinal output:\n{test_run_result.stdout}\n{test_run_result.stderr}")
        print(f"Tests still failing after {max_retries} attempts. See error_log.txt.")
        break
    print(f"Attempt {attempt + 1} of {max_retries} to fix failing tests...")
    test_code = fix_test(test_run_result.stdout, test_code, java_code)
    test_compile_result = compile_test(test_code, test_class_name)
    if test_compile_result.returncode != 0:
        test_run_result = test_compile_result
        test_run_result.returncode = 1
    else:
        test_run_result = run_tests(test_class_name)
        print(test_run_result.stdout)
    attempt += 1

if test_run_result.returncode == 0:
    print("All unit tests passed!")