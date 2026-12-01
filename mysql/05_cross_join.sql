USE join_demo;
SELECT s.student_name, d.department_name
FROM Students s
CROSS JOIN Departments d;
