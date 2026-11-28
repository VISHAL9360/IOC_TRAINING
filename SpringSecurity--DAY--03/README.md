# Spring Boot Security - DAY 03

Spring Boot REST API with Spring Security, In-Memory Authentication, BCrypt Password Encoding, and Role-Based Authorization.

## Features Added in DAY 03
1. **Spring Security Dependency**: `spring-boot-starter-security`
2. **In-Memory Users**:
   - Username: `user`, Password: `user123`, Role: `ROLE_USER`
   - Username: `admin`, Password: `admin123`, Roles: `ROLE_ADMIN`, `ROLE_USER`
3. **Password Encoder**: `BCryptPasswordEncoder`
4. **Security Filter Chain**:
   - CSRF Disabled for API operations
   - HTTP Basic Authentication enabled (`httpBasic`)
   - Role-Based Access Control:
     - `/public/**`: Publicly accessible (`permitAll`)
     - `GET /students/**`: Accessible by `USER` and `ADMIN`
     - `POST /students/**`: Restricted to `ADMIN`
     - `PUT /students/**`: Restricted to `ADMIN`
     - `PATCH /students/**`: Restricted to `ADMIN`
     - `DELETE /students/**`: Restricted to `ADMIN`
     - `/user/**`: Accessible by `USER` and `ADMIN`
     - `/admin/**`: Restricted to `ADMIN`
     - All other requests require authentication
