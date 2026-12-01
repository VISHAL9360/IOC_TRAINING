USE join_demo;
SELECT student_id, student_name, department_id, department_name
FROM Students
NATURAL JOIN Departments;
