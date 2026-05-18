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
