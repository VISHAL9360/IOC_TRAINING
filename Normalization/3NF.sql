CREATE DATABASE Comdb;
USE Comdb;

CREATE TABLE Department (
    Dept_ID VARCHAR(10) PRIMARY KEY,
    Dept_Name VARCHAR(50)
);

CREATE TABLE Employee (
    Emp_ID INT PRIMARY KEY,
    Emp_Name VARCHAR(50),
    Dept_ID VARCHAR(10),
    FOREIGN KEY (Dept_ID) REFERENCES Department(Dept_ID)
);

INSERT INTO Department (Dept_ID, Dept_Name) VALUES
('D1', 'IT'),
('D2', 'HR'),
('D3', 'Sales');

INSERT INTO Employee (Emp_ID, Emp_Name, Dept_ID) VALUES
(101, 'Ravi', 'D1'),
(102, 'Kumar', 'D2'),
(103, 'Arun', 'D1'),
(104, 'Oviya', 'D3');

SELECT * FROM Department;
SELECT * FROM Employee;

SELECT
    E.Emp_ID,
    E.Emp_Name,
    D.Dept_ID,
    D.Dept_Name
FROM Employee AS E
INNER JOIN Department AS D
    ON E.Dept_ID = D.Dept_ID;
