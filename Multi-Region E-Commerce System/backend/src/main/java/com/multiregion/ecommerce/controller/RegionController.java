package com.multiregion.ecommerce.controller;

import com.multiregion.ecommerce.dto.RegionDtos.*;
import com.multiregion.ecommerce.security.UserPrincipal;
import com.multiregion.ecommerce.service.RegionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping
    public ResponseEntity<List<RegionDto>> listRegions(
            @RequestParam(defaultValue = "true") boolean activeOnly) {
        return ResponseEntity.ok(regionService.listRegions(activeOnly));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RegionDto> createRegion(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RegionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(regionService.createRegion(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RegionDto> updateRegion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RegionRequest request) {
        return ResponseEntity.ok(regionService.updateRegion(principal.getId(), id, request));
    }
}
