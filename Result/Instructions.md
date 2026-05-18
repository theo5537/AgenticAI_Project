
**1. MySQL Database Setup Commands:**
Run the following exactly as written in your MySQL CLI (adjusting user credentials if necessary) to prepare the initial state.

```sql
DROP DATABASE IF EXISTS coursereg;
CREATE DATABASE coursereg;
USE coursereg;

CREATE TABLE students (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) UNIQUE,
    password VARCHAR(255),
    name VARCHAR(255),
    branch VARCHAR(255)
);

CREATE TABLE courses (
    id VARCHAR(255) PRIMARY KEY,
    title VARCHAR(255),
    department VARCHAR(255),
    credits INT,
    capacity INT,
    enrolled INT,
    professor VARCHAR(255),
    instructors VARCHAR(255),
    prerequisites VARCHAR(255)
);

CREATE TABLE student_courses (
    student_id INT,
    course_id VARCHAR(255),
    status VARCHAR(255),
    PRIMARY KEY (student_id, course_id)
);

INSERT INTO students (id, username, password, name, branch) VALUES 
(1, 'student1', 'pass123', 'Alice', 'CS'),
(2, 'student2', 'pass456', 'Bob', 'ME');

INSERT INTO courses (id, title, department, credits, capacity, enrolled, professor, instructors, prerequisites) VALUES 
('CS101', 'Intro to Programming', 'CS', 3, 50, 50, 'Dr. Smith', 'Alan, Grace', 'none'),
('CS102', 'Data Structures', 'CS', 4, 40, 25, 'Dr. Jones', 'Linus', 'CS101'),
('CS301', 'Operating Systems', 'CS', 4, 30, 10, 'Dr. Turing', 'Ada', 'CS102'),
('MAT101', 'Calculus I', 'Mathematics', 4, 100, 80, 'Dr. Gauss', 'Isaac', 'none'),
('PHY101', 'Physics I', 'Physics', 4, 100, 90, 'Dr. Curie', 'Niels', 'none');

INSERT INTO student_courses (student_id, course_id, status) VALUES 
(1, 'CS101', 'completed'),
(1, 'MAT101', 'completed'),
(2, 'ME101', 'completed');
```

**2. Compilation Command:**
Download standard JDBC (`mysql-connector-j-8.x.x.jar`) and Gson (`gson-2.10.1.jar`). Place them in the same directory as the Java files.
```bash
javac -cp "gson-2.10.1.jar:." Main.java
```
*(Note for Windows: Replace `:` with `;` in the classpath arguments for all shell commands)*

**3. Test Compilation and Execution Command:**
Requires JUnit 5 standalone console jar.
```bash
javac -cp "junit-platform-console-standalone-1.9.3.jar:." MainTest.java
java -jar junit-platform-console-standalone-1.9.3.jar -cp "." --select-class MainTest
```

**4. Running the Backend Server:**
Ensure the MySQL server is actively running. Run the java server providing the database connector and gson library on the classpath:
```bash
java -cp "mysql-connector-j-8.0.33.jar:gson-2.10.1.jar:." Main
```

Open a modern web browser and navigate to `http://localhost:8080/` to use the application. Log in with `student1` / `pass123` to test functionality.