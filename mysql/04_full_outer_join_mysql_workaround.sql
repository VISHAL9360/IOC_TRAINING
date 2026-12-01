USE join_demo;
SELECT s.student_id, s.student_name, d.department_name
FROM Students s
LEFT JOIN Departments d
    ON s.department_id = d.department_id
UNION
SELECT s.student_id, s.student_name, d.department_name
FROM Students s
RIGHT JOIN Departments d
    ON s.department_id = d.department_id;
