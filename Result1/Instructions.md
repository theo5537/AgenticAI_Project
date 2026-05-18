
**1. MySQL Database Setup**
Run these SQL commands in your MySQL CLI (e.g., `mysql -u root -p`):

```sql
-- Ensure your MySQL server is running.
-- Replace 'root' with your actual MySQL user and password in Main.java if different.

DROP DATABASE IF EXISTS coursedb;
CREATE DATABASE coursedb;
USE coursedb;

CREATE TABLE students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    branch VARCHAR(100) NOT NULL
);

CREATE TABLE courses (
    course_id VARCHAR(50) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    department VARCHAR(100) NOT NULL,
    credits INT NOT NULL,
    capacity INT NOT NULL,
    current_enrolled INT NOT NULL DEFAULT 0,
    professor VARCHAR(255) NOT NULL,
    instructors TEXT, -- Comma-separated string
    prerequisites TEXT -- Comma-separated string, or 'none'
);

CREATE TABLE student_courses (
    student_id INT NOT NULL,
    course_id VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL, -- 'completed' or 'enrolled'
    PRIMARY KEY (student_id, course_id)
);

INSERT INTO students (username, password, full_name, branch) VALUES
('student1', 'pass123', 'Alice', 'CS'),
('student2', 'pass456', 'Bob', 'ME');

INSERT INTO courses (course_id, title, department, credits, capacity, current_enrolled, professor, instructors, prerequisites) VALUES
('CS101', 'Intro to Programming', 'CS', 3, 50, 50, 'Dr. Smith', 'Alan, Grace', 'none'),
('CS102', 'Data Structures', 'CS', 4, 40, 25, 'Dr. Jones', 'Linus', 'CS101'),
('CS301', 'Operating Systems', 'CS', 4, 30, 10, 'Dr. Turing', 'Ada', 'CS102'),
('MAT101', 'Calculus I', 'Mathematics', 4, 100, 80, 'Dr. Gauss', 'Isaac', 'none'),
('PHY101', 'Physics I', 'Physics', 4, 100, 90, 'Dr. Curie', 'Niels', 'none');

-- Dummy data for student_courses:
-- Student 1: Alice (CS) - Completed: CS101, MAT101
INSERT INTO student_courses (student_id, course_id, status) VALUES
((SELECT student_id FROM students WHERE username = 'student1'), 'CS101', 'completed'),
((SELECT student_id FROM students WHERE username = 'student1'), 'MAT101', 'completed');
-- Note: "ME101" for student2 is explicitly omitted here as it is not present in the "courses" table per the provided "exactly 5 courses" constraint.
```

**2. Java Compilation Command**
First, download the necessary JAR files and place them in a `lib` directory in your project's root:
*   `gson-2.10.1.jar` (e.g., from Maven Central)
*   `mysql-connector-java-8.0.x.jar` (replace `x` with your specific version, from MySQL Downloads)
*   `junit-platform-console-standalone-1.9.3.jar` (for running JUnit 5 tests)

Ensure `Main.java`, `MainTest.java`, and `index.html` are in the same directory as the `lib` folder.

```bash
# On Linux/macOS:
javac -cp "lib/gson-2.10.1.jar:lib/mysql-connector-java-8.0.x.jar:lib/junit-platform-console-standalone-1.9.3.jar" Main.java MainTest.java

# On Windows (replace ':' with ';'):
javac -cp "lib/gson-2.10.1.jar;lib/mysql-connector-java-8.0.x.jar;lib/junit-platform-console-standalone-1.9.3.jar" Main.java MainTest.java
```

**3. Java Run Command**
To run the backend application:

```bash
# On Linux/macOS:
java -cp ".:lib/gson-2.10.1.jar:lib/mysql-connector-java-8.0.x.jar" Main

# On Windows (replace ':' with ';' and '.' with current directory symbol):
java -cp ".;lib/gson-2.10.1.jar;lib/mysql-connector-java-8.0.x.jar" Main
```
After running this command, the server will start on `http://localhost:8080`. Open `http://localhost:8080` in your web browser.

To run the JUnit 5 tests:

```bash
# On Linux/macOS/Windows:
java -jar lib/junit-platform-console-standalone-1.9.3.jar --classpath . --scan-classpath --include-classname MainTest
```

**4. JDK and MySQL Installation Notes**
*   **JDK:** Ensure you have Java Development Kit (JDK) version 8 or higher installed on your system. Verify by running `java -version` and `javac -version` in your terminal. You can download it from Oracle or AdoptOpenJDK.
*   **MySQL:** Ensure MySQL Server version 8.0.x is installed and running on your local machine. You can download it from the official MySQL website. Make sure the MySQL user specified in `Main.java` (e.g., `root`) has the necessary permissions to create and interact with the `coursedb` database.