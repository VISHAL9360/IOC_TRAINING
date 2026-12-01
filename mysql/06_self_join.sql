USE join_demo;
SELECT e.employee_name AS Employee, m.employee_name AS Manager
FROM Employees e
LEFT JOIN Employees m
    ON e.manager_id = m.employee_id;
