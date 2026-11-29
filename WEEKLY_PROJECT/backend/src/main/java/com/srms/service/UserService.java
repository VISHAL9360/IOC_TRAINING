package com.srms.service;

import com.srms.dto.PageResponse;
import com.srms.dto.UserDto;
import com.srms.enums.AccountStatus;
import com.srms.enums.Role;

import java.util.List;

public interface UserService {
    PageResponse<UserDto.UserResponse> getUsers(String search, Role role, AccountStatus status, int page, int size);
    UserDto.UserResponse getUserById(Long id);
    UserDto.UserResponse createUser(UserDto.CreateUserRequest request);
    UserDto.UserResponse updateUser(Long id, UserDto.UpdateUserRequest request);
    UserDto.UserResponse updateUserStatus(Long id, UserDto.UpdateUserStatusRequest request);
    List<UserDto.UserResponse> getActiveAgents();
}
