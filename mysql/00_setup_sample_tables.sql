CREATE DATABASE IF NOT EXISTS join_demo;
USE join_demo;

DROP TABLE IF EXISTS Students;
DROP TABLE IF EXISTS Departments;
DROP TABLE IF EXISTS Employees;

CREATE TABLE Students (
    student_id INT PRIMARY KEY,
    student_name VARCHAR(50),
    department_id INT
);

CREATE TABLE Departments (
    department_id INT PRIMARY KEY,
    department_name VARCHAR(50)
);

INSERT INTO Students VALUES
(1, 'Arun', 101),
(2, 'Bala', 102),
(3, 'Charan', 101),
(4, 'David', 103),
(5, 'Ethan', NULL);

INSERT INTO Departments VALUES
(101, 'CSE'),
(102, 'ECE'),
(103, 'IT'),
(104, 'AI&DS');

CREATE TABLE Employees (
    employee_id INT PRIMARY KEY,
    employee_name VARCHAR(50),
    manager_id INT
);

INSERT INTO Employees VALUES
(1, 'Raj', NULL),
(2, 'Kumar', 1),
(3, 'Priya', 1),
(4, 'Ajay', 2),
(5, 'Divya', 2);
