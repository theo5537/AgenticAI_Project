from google import genai
import re
import subprocess

client = genai.Client(api_key="key")

JDBC_JAR = r'C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar'
JUNIT_JAR = r'C:\FullStackAgent\JAR\junit-platform-console-standalone-6.1.0-M1.jar'
GSON_JAR = r'C:\FullStackAgent\JAR\gson-2.10.1.jar'
CP = f'{JDBC_JAR};{JUNIT_JAR};{GSON_JAR}'
RESULT_DIR = "Result"

def fail(message, response):
    print(message)
    with open(f"{RESULT_DIR}\\response.txt", "w", encoding="utf-8") as f:
        f.write(str(response))
    exit()

def compile_code(script, class_name):
    with open(f"{RESULT_DIR}\\{class_name}.java", "w") as f:
        f.write(script)
    return subprocess.run(
        ['javac', '--release', '8', '-cp', CP, f'{RESULT_DIR}\\{class_name}.java'],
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

# ── Generate the project ───────────────────────────────────────────────────
with open("proompt.txt", "r") as f:
    prompt = f.read()

api_response = client.models.generate_content(model='gemini-3.1-pro-preview', contents=prompt)
response = api_response.text

if response is None:
    print("CRITICAL ERROR: The API blocked the response.")
    if api_response.candidates:
        print(f"Finish Reason: {api_response.candidates[0].finish_reason}")
    else:
        print("No candidates returned. Likely a major safety block.")
    exit()

# ── Extract HTML ───────────────────────────────────────────────────────────
try:
    html_code = re.search(r"```html\s*(.*?)```", response, re.DOTALL)
    with open(f"{RESULT_DIR}\\index.html", "w", encoding='utf-8') as f:
        f.write(html_code.group(1))
except Exception as e:
    fail(f"HTML Error: {e}", response)

# ── Extract, compile, and self-heal Java ──────────────────────────────────
try:
    java_blocks = re.findall(r"```\s*java\s*(.*?)```", response, re.DOTALL)
    print(f"Found {len(java_blocks)} java blocks in response")
    for i, block in enumerate(re.findall(r"```\s*\w+", response)):
        print(f"Block {i}: {block}")
    if not java_blocks:
        raise Exception("No Java code block found in response")

    java_code = java_blocks[0]
    class_names = re.findall(r"\bpublic class\s+(\w+)", java_code)
    if not class_names:
        raise Exception("No public class found in Java code")

    class_name = class_names[-1]
    compile_result = compile_code(java_code, class_name)

    max_retries = 3
    attempt = 0
    while compile_result.returncode != 0:
        if attempt >= max_retries:
            with open(f"{RESULT_DIR}\\error_log.txt", "w", encoding="utf-8") as f:
                f.write(f"{class_name}.java failed after {max_retries} attempts.\n\nFinal error:\n{compile_result.stderr}")
            fail(f"Failed to fix {class_name}.java after {max_retries} attempts.", response)
        print(f"Attempt {attempt + 1} of {max_retries} to fix {class_name}.java...")
        java_code = solve_error(compile_result.stderr, java_code)
        compile_result = compile_code(java_code, class_name)
        attempt += 1

    print(f"{class_name}.java compiled successfully.")

    with open(f"{RESULT_DIR}\\class_name.txt", "w") as f:
        f.write(class_name)

except Exception as e:
    fail(f"Java Error: {e}", response)

# ── Extract SQL ────────────────────────────────────────────────────────────
try:
    sql_code = re.search(r"```\s*sql\s*(.*?)```", response, re.DOTALL)
    with open(f"{RESULT_DIR}\\db.sql", "w", encoding='utf-8') as f:
        f.write(sql_code.group(1))
except Exception as e:
    fail(f"SQL Error: {e}", response)

# ── Extract Instructions ───────────────────────────────────────────────────
try:
    instructions = re.search(r"(?i)Project Setup and task list.*?\n(.*)", response, re.DOTALL)
    with open(f"{RESULT_DIR}\\Instructions.md", "w", encoding='utf-8') as f:
        f.write(instructions.group(1))
except Exception as e:
    print(f"Instruction Error: {e}")
    exit()

print("Code generation complete. Run functional_test.py next.")