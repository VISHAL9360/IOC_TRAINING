package com.srms.service.impl;

import com.srms.dto.AuthDto;
import com.srms.entity.PasswordResetToken;
import com.srms.entity.RefreshToken;
import com.srms.entity.User;
import com.srms.enums.AccountStatus;
import com.srms.enums.Role;
import com.srms.exception.BusinessRuleException;
import com.srms.exception.DuplicateResourceException;
import com.srms.exception.ResourceNotFoundException;
import com.srms.mapper.EntityMapper;
import com.srms.repository.PasswordResetTokenRepository;
import com.srms.repository.RefreshTokenRepository;
import com.srms.repository.UserRepository;
import com.srms.security.CustomUserDetails;
import com.srms.security.JwtService;
import com.srms.security.SecurityUtils;
import com.srms.service.AuditLogService;
import com.srms.service.AuthService;
import com.srms.util.TokenHashUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    public static final String REFRESH_COOKIE_NAME = "srms_refresh_token";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;
    private final long refreshExpirationMs;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public AuthServiceImpl(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            SecurityUtils securityUtils,
            AuditLogService auditLogService,
            EntityMapper mapper,
            @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs,
            @Value("${app.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.cookie.same-site:Lax}") String cookieSameSite) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.securityUtils = securityUtils;
        this.auditLogService = auditLogService;
        this.mapper = mapper;
        this.refreshExpirationMs = refreshExpirationMs;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
    }

    @Override
    @Transactional
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request, HttpServletResponse response) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setRole(Role.CUSTOMER);
        user.setAccountStatus(AccountStatus.ACTIVE);

        User saved = userRepository.save(user);
        auditLogService.record(saved, "USER_REGISTERED", "USER", saved.getId(), "Self-registered customer account");
        return issueSession(saved, response);
    }

    @Override
    @Transactional
    public AuthDto.AuthResponse login(AuthDto.LoginRequest request, HttpServletResponse response) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword()));

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Account is " + user.getAccountStatus().name().toLowerCase());
        }

        auditLogService.record(user, "USER_LOGIN", "USER", user.getId(), "Successful login");
        return issueSession(user, response);
    }

    @Override
    @Transactional
    public AuthDto.AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawRefresh = extractRefreshCookie(request);
        if (rawRefresh == null || rawRefresh.isBlank()) {
            throw new BusinessRuleException("Refresh token cookie is missing");
        }

        String hash = TokenHashUtil.sha256Hex(rawRefresh);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessRuleException("Invalid refresh token"));

        if (Boolean.TRUE.equals(stored.getRevoked()) || stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Refresh token is expired or revoked");
        }

        User user = stored.getUser();
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("User account is not active");
        }

        // Rotate refresh token
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueSession(user, response);
    }

    @Override
    @Transactional
    public AuthDto.MessageResponse logout(HttpServletRequest request, HttpServletResponse response) {
        String rawRefresh = extractRefreshCookie(request);
        if (rawRefresh != null && !rawRefresh.isBlank()) {
            String hash = TokenHashUtil.sha256Hex(rawRefresh);
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }
        clearRefreshCookie(response);
        return new AuthDto.MessageResponse("Logged out successfully");
    }

    @Override
    @Transactional
    public AuthDto.MessageResponse forgotPassword(AuthDto.ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .map(user -> {
                    passwordResetTokenRepository.invalidateAllByUserId(user.getId());
                    String rawToken = TokenHashUtil.generateOpaqueToken();
                    PasswordResetToken resetToken = new PasswordResetToken();
                    resetToken.setUser(user);
                    resetToken.setTokenHash(TokenHashUtil.sha256Hex(rawToken));
                    resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(30));
                    resetToken.setUsed(false);
                    passwordResetTokenRepository.save(resetToken);

                    log.info("Password reset token generated for {} (valid 30m): {}", user.getEmail(), rawToken);
                    auditLogService.record(user, "PASSWORD_RESET_REQUESTED", "USER", user.getId(), "Generated password reset token");
                    return new AuthDto.MessageResponse(
                            "If an account exists for that email, password reset instructions have been issued.",
                            rawToken
                    );
                })
                .orElseGet(() -> new AuthDto.MessageResponse(
                        "If an account exists for that email, password reset instructions have been issued."
                ));
    }

    @Override
    @Transactional
    public AuthDto.MessageResponse resetPassword(AuthDto.ResetPasswordRequest request) {
        String hash = TokenHashUtil.sha256Hex(request.getToken().trim());
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessRuleException("Invalid or expired password reset token"));

        if (Boolean.TRUE.equals(token.getUsed()) || token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Password reset token has expired or already been used");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        token.setUsed(true);
        passwordResetTokenRepository.save(token);
        refreshTokenRepository.revokeAllByUserId(user.getId());

        auditLogService.record(user, "PASSWORD_RESET_COMPLETED", "USER", user.getId(), "Password updated via reset token");
        return new AuthDto.MessageResponse("Password has been reset successfully. You may now log in.");
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDto.UserSummary getCurrentUser() {
        Long userId = securityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return mapper.toUserSummary(user);
    }

    private AuthDto.AuthResponse issueSession(User user, HttpServletResponse response) {
        CustomUserDetails details = new CustomUserDetails(user);
        String accessToken = jwtService.generateAccessToken(details);

        String rawRefresh = TokenHashUtil.generateOpaqueToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(TokenHashUtil.sha256Hex(rawRefresh));
        refreshToken.setExpiresAt(LocalDateTime.now().plus(Duration.ofMillis(refreshExpirationMs)));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);

        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, rawRefresh)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/auth")
                .maxAge(Duration.ofMillis(refreshExpirationMs))
                .sameSite(cookieSameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        AuthDto.AuthResponse authResponse = new AuthDto.AuthResponse();
        authResponse.setAccessToken(accessToken);
        authResponse.setExpiresInMs(jwtService.getAccessExpirationMs());
        authResponse.setUser(mapper.toUserSummary(user));
        return authResponse;
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/auth")
                .maxAge(0)
                .sameSite(cookieSameSite)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies)
                .filter(c -> REFRESH_COOKIE_NAME.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
