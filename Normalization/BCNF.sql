CREATE DATABASE BCNF_DB;
USE BCNF_DB;

CREATE TABLE Instructor_Course (
    Instructor VARCHAR(50) PRIMARY KEY,
    Course VARCHAR(50)
);

CREATE TABLE Student_Instructor (
    Student VARCHAR(50),
    Instructor VARCHAR(50),
    PRIMARY KEY (Student, Instructor),
    FOREIGN KEY (Instructor) REFERENCES Instructor_Course(Instructor)
);

INSERT INTO Instructor_Course (Instructor, Course) VALUES
('Kumar', 'Java'),
('Priya', 'Python'),
('Arun', 'DBMS');

INSERT INTO Student_Instructor (Student, Instructor) VALUES
('Ravi', 'Kumar'),
('Arun', 'Priya'),
('Ravi', 'Priya'),
('Kumar', 'Arun');

SELECT * FROM Instructor_Course;
SELECT * FROM Student_Instructor;

SELECT
    S.Student,
    S.Instructor,
    I.Course
FROM Student_Instructor AS S
INNER JOIN Instructor_Course AS I
    ON S.Instructor = I.Instructor;
