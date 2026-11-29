package com.srms.service;

import com.srms.dto.AuthDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    AuthDto.AuthResponse register(AuthDto.RegisterRequest request, HttpServletResponse response);
    AuthDto.AuthResponse login(AuthDto.LoginRequest request, HttpServletResponse response);
    AuthDto.AuthResponse refresh(HttpServletRequest request, HttpServletResponse response);
    AuthDto.MessageResponse logout(HttpServletRequest request, HttpServletResponse response);
    AuthDto.MessageResponse forgotPassword(AuthDto.ForgotPasswordRequest request);
    AuthDto.MessageResponse resetPassword(AuthDto.ResetPasswordRequest request);
    AuthDto.UserSummary getCurrentUser();
}
