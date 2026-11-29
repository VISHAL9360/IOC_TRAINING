package com.srms.controller;

import com.srms.dto.CategoryDto;
import com.srms.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Categories & SLA Policies", description = "Service category taxonomy and SLA policy configuration")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/api/categories")
    @Operation(summary = "List service categories and subcategories")
    public ResponseEntity<List<CategoryDto.CategoryResponse>> listCategories(
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(categoryService.getCategories(includeInactive));
    }

    @PostMapping("/api/categories")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a service category (Admin only)")
    public ResponseEntity<CategoryDto.CategoryResponse> createCategory(
            @Valid @RequestBody CategoryDto.CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(request));
    }

    @PutMapping("/api/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a service category (Admin only)")
    public ResponseEntity<CategoryDto.CategoryResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryDto.CategoryRequest request) {
        return ResponseEntity.ok(categoryService.updateCategory(id, request));
    }

    @DeleteMapping("/api/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate a service category (Admin only)")
    public ResponseEntity<CategoryDto.CategoryResponse> deactivateCategory(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.deactivateCategory(id));
    }

    @PostMapping("/api/categories/{id}/subcategories")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a subcategory to a category (Admin only)")
    public ResponseEntity<CategoryDto.SubcategoryResponse> addSubcategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryDto.SubcategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.addSubcategory(id, request));
    }

    @GetMapping("/api/sla-policies")
    @Operation(summary = "List SLA policies by priority")
    public ResponseEntity<List<CategoryDto.SlaPolicyResponse>> listSlaPolicies() {
        return ResponseEntity.ok(categoryService.getSlaPolicies());
    }

    @PutMapping("/api/sla-policies/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update SLA response and resolution targets (Admin only)")
    public ResponseEntity<CategoryDto.SlaPolicyResponse> updateSlaPolicy(
            @PathVariable Long id,
            @Valid @RequestBody CategoryDto.UpdateSlaPolicyRequest request) {
        return ResponseEntity.ok(categoryService.updateSlaPolicy(id, request));
    }
}
