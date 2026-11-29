package com.srms.service;

import com.srms.dto.CategoryDto;

import java.util.List;

public interface CategoryService {
    List<CategoryDto.CategoryResponse> getCategories(boolean includeInactive);
    CategoryDto.CategoryResponse createCategory(CategoryDto.CategoryRequest request);
    CategoryDto.CategoryResponse updateCategory(Long id, CategoryDto.CategoryRequest request);
    CategoryDto.CategoryResponse deactivateCategory(Long id);
    CategoryDto.SubcategoryResponse addSubcategory(Long categoryId, CategoryDto.SubcategoryRequest request);
    List<CategoryDto.SlaPolicyResponse> getSlaPolicies();
    CategoryDto.SlaPolicyResponse updateSlaPolicy(Long id, CategoryDto.UpdateSlaPolicyRequest request);
}
