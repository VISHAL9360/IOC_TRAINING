package com.multiregion.ecommerce.controller;

import com.multiregion.ecommerce.dto.AuthDtos.*;
import com.multiregion.ecommerce.security.UserPrincipal;
import com.multiregion.ecommerce.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileDto> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getId()));
    }

    @PatchMapping("/me/region")
    public ResponseEntity<UserProfileDto> updateRegionPreference(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateRegionPreferenceRequest request) {
        return ResponseEntity.ok(authService.updatePreferredRegion(principal.getId(), request));
    }
}
