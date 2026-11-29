package com.srms.dto;

import com.srms.enums.AccountStatus;
import com.srms.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class UserDto {

    public static class UserResponse {
        private Long id;
        private String fullName;
        private String email;
        private String phone;
        private Role role;
        private AccountStatus accountStatus;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private long assignedOpenCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
        public AccountStatus getAccountStatus() { return accountStatus; }
        public void setAccountStatus(AccountStatus accountStatus) { this.accountStatus = accountStatus; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
        public long getAssignedOpenCount() { return assignedOpenCount; }
        public void setAssignedOpenCount(long assignedOpenCount) { this.assignedOpenCount = assignedOpenCount; }
    }

    public static class CreateUserRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100)
        private String password;

        @Size(max = 30)
        private String phone;

        @NotNull(message = "Role is required")
        private Role role;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
    }

    public static class UpdateUserRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @Size(max = 30)
        private String phone;

        @NotNull(message = "Role is required")
        private Role role;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
    }

    public static class UpdateUserStatusRequest {
        @NotNull(message = "Account status is required")
        private AccountStatus accountStatus;

        public AccountStatus getAccountStatus() { return accountStatus; }
        public void setAccountStatus(AccountStatus accountStatus) { this.accountStatus = accountStatus; }
    }
}
