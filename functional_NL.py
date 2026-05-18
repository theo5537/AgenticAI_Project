from google import genai
import re
import os

client = genai.Client(api_key="key")

RESULT_DIR = "Result"

# ── Read the product spec ──────────────────────────────────────────────────
with open("proompt.txt", "r") as f:
    spec = f.read()

# ── Generate natural language functional test cases ────────────────────────
print("Analyzing product spec and generating functional test cases...")

test_case_prompt = f"""
You are a senior QA engineer with deep experience writing functional test plans for web applications.

Below is a product requirements document (PRD) for a full-stack application:

--- PRODUCT SPEC ---
{spec}

Your task is to produce a comprehensive set of functional test cases written in plain English.

Structure your output exactly as follows:

For each test case, use this format:
  TC-<number>: <Short Test Case Title>
  Category:    <e.g. Authentication, Dashboard, Course Registration, Search, Modal, Validation>
  Precondition: <What must be true before this test runs, e.g. user is logged in, database has dummy data>
  Steps:
    1. <Step one>
    2. <Step two>
    ...
  Expected Result: <What should happen if the system is working correctly>
  Type: <Positive | Negative | Edge Case>

Rules:
- Cover every feature mentioned in the spec exhaustively.
- Include both positive tests (happy path) and negative tests (invalid input, boundary conditions, error states).
- Group test cases under clear section headers like ## Authentication, ## Dashboard, ## Course Registration, etc.
- Do NOT write any code. Plain English only.
- Be specific — reference actual dummy data from the spec (e.g. username: student1, password: pass123) where relevant.
- For validation rules (capacity, prerequisites, credit limit), write separate test cases for each boundary condition.
- Include at least one edge case per major feature.
- Number test cases sequentially across all sections (TC-001, TC-002, ...).
"""

response = client.models.generate_content(
    model="gemini-3-flash-preview",
    contents=test_case_prompt
)

test_cases_text = response.text

# ── Save output ────────────────────────────────────────────────────────────
os.makedirs(RESULT_DIR, exist_ok=True)
output_path = f"{RESULT_DIR}\\functional_test_cases.txt"
with open(output_path, "w", encoding="utf-8") as f:
    f.write(test_cases_text)

print(f"Functional test cases saved to {output_path}")
print("\n--- Preview (first 80 lines) ---\n")
lines = test_cases_text.splitlines()
for line in lines[:80]:
    print(line)
if len(lines) > 80:
    print(f"\n... and {len(lines) - 80} more lines. See {output_path} for the full output.")