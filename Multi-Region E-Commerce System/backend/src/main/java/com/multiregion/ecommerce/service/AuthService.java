package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.AuthDtos.*;
import com.multiregion.ecommerce.entity.User;
import com.multiregion.ecommerce.enums.AccountStatus;
import com.multiregion.ecommerce.enums.Role;
import com.multiregion.ecommerce.exception.DuplicateResourceException;
import com.multiregion.ecommerce.exception.ResourceNotFoundException;
import com.multiregion.ecommerce.repository.RegionRepository;
import com.multiregion.ecommerce.repository.UserRepository;
import com.multiregion.ecommerce.security.JwtService;
import com.multiregion.ecommerce.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RegionRepository regionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(
            UserRepository userRepository,
            RegionRepository regionRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.regionRepository = regionRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("An account with email " + request.email() + " already exists");
        }
        String regionCode = normalizeRegionCode(request.preferredRegionCode());
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPhone(request.phone());
        user.setRole(Role.CUSTOMER);
        user.setPreferredRegionCode(regionCode);
        user.setAccountStatus(AccountStatus.ACTIVE);

        User saved = userRepository.save(user);
        auditLogService.log(saved.getId(), "USER_REGISTERED", "USER", saved.getId(), "Customer registered with preferred region " + regionCode);

        UserPrincipal principal = new UserPrincipal(saved);
        return new AuthResponse(jwtService.generateToken(principal), toProfile(saved));
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserPrincipal principal = new UserPrincipal(user);
        return new AuthResponse(jwtService.generateToken(principal), toProfile(user));
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toProfile(user);
    }

    @Transactional
    public UserProfileDto updatePreferredRegion(Long userId, UpdateRegionPreferenceRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String regionCode = normalizeRegionCode(request.preferredRegionCode());
        user.setPreferredRegionCode(regionCode);
        User saved = userRepository.save(user);
        return toProfile(saved);
    }

    private String normalizeRegionCode(String regionCode) {
        if (regionCode == null || regionCode.isBlank()) {
            return "US-EAST";
        }
        return regionRepository.findByRegionCodeIgnoreCase(regionCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + regionCode))
                .getRegionCode();
    }

    public UserProfileDto toProfile(User user) {
        return new UserProfileDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getPreferredRegionCode(),
                user.getAccountStatus());
    }
}
