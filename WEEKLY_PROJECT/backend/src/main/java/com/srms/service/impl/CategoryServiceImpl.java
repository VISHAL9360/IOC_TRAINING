package com.srms.service.impl;

import com.srms.dto.CategoryDto;
import com.srms.entity.Category;
import com.srms.entity.SlaPolicy;
import com.srms.entity.Subcategory;
import com.srms.entity.User;
import com.srms.exception.BusinessRuleException;
import com.srms.exception.DuplicateResourceException;
import com.srms.exception.ResourceNotFoundException;
import com.srms.mapper.EntityMapper;
import com.srms.repository.CategoryRepository;
import com.srms.repository.SlaPolicyRepository;
import com.srms.repository.SubcategoryRepository;
import com.srms.repository.UserRepository;
import com.srms.security.SecurityUtils;
import com.srms.service.AuditLogService;
import com.srms.service.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final SubcategoryRepository subcategoryRepository;
    private final SlaPolicyRepository slaPolicyRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    public CategoryServiceImpl(
            CategoryRepository categoryRepository,
            SubcategoryRepository subcategoryRepository,
            SlaPolicyRepository slaPolicyRepository,
            UserRepository userRepository,
            SecurityUtils securityUtils,
            AuditLogService auditLogService,
            EntityMapper mapper) {
        this.categoryRepository = categoryRepository;
        this.subcategoryRepository = subcategoryRepository;
        this.slaPolicyRepository = slaPolicyRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
        this.auditLogService = auditLogService;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto.CategoryResponse> getCategories(boolean includeInactive) {
        List<Category> list = includeInactive
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findByActiveTrueOrderByNameAsc();
        return list.stream().map(mapper::toCategoryResponse).toList();
    }

    @Override
    @Transactional
    public CategoryDto.CategoryResponse createCategory(CategoryDto.CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }

        Category category = new Category();
        category.setName(name);
        category.setDescription(request.getDescription());
        category.setActive(request.getActive() != null ? request.getActive() : true);
        if (request.getDefaultSlaPolicyId() != null) {
            SlaPolicy policy = slaPolicyRepository.findById(request.getDefaultSlaPolicyId())
                    .orElseThrow(() -> new ResourceNotFoundException("SLA policy not found"));
            category.setDefaultSlaPolicy(policy);
        }

        Category saved = categoryRepository.save(category);
        auditLogService.record(getActor(), "CATEGORY_CREATED", "CATEGORY", saved.getId(), "Created category " + saved.getName());
        return mapper.toCategoryResponse(saved);
    }

    @Override
    @Transactional
    public CategoryDto.CategoryResponse updateCategory(Long id, CategoryDto.CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Category name already in use: " + name);
        }

        category.setName(name);
        category.setDescription(request.getDescription());
        if (request.getActive() != null) {
            category.setActive(request.getActive());
        }
        if (request.getDefaultSlaPolicyId() != null) {
            SlaPolicy policy = slaPolicyRepository.findById(request.getDefaultSlaPolicyId())
                    .orElseThrow(() -> new ResourceNotFoundException("SLA policy not found"));
            category.setDefaultSlaPolicy(policy);
        } else {
            category.setDefaultSlaPolicy(null);
        }

        Category saved = categoryRepository.save(category);
        auditLogService.record(getActor(), "CATEGORY_UPDATED", "CATEGORY", saved.getId(), "Updated category " + saved.getName());
        return mapper.toCategoryResponse(saved);
    }

    @Override
    @Transactional
    public CategoryDto.CategoryResponse deactivateCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        category.setActive(false);
        Category saved = categoryRepository.save(category);
        auditLogService.record(getActor(), "CATEGORY_DEACTIVATED", "CATEGORY", saved.getId(), "Deactivated category " + saved.getName());
        return mapper.toCategoryResponse(saved);
    }

    @Override
    @Transactional
    public CategoryDto.SubcategoryResponse addSubcategory(Long categoryId, CategoryDto.SubcategoryRequest request) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
        String name = request.getName().trim();
        if (subcategoryRepository.existsByCategoryIdAndNameIgnoreCase(categoryId, name)) {
            throw new DuplicateResourceException("Subcategory already exists under this category: " + name);
        }

        Subcategory sub = new Subcategory();
        sub.setCategory(category);
        sub.setName(name);
        sub.setDescription(request.getDescription());
        sub.setActive(true);
        Subcategory saved = subcategoryRepository.save(sub);
        return mapper.toSubcategoryResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto.SlaPolicyResponse> getSlaPolicies() {
        return slaPolicyRepository.findAll().stream().map(mapper::toSlaPolicyResponse).toList();
    }

    @Override
    @Transactional
    public CategoryDto.SlaPolicyResponse updateSlaPolicy(Long id, CategoryDto.UpdateSlaPolicyRequest request) {
        if (request.getResolutionTimeMinutes() < request.getResponseTimeMinutes()) {
            throw new BusinessRuleException("Resolution time must be greater than or equal to response time");
        }
        SlaPolicy policy = slaPolicyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SLA policy not found with id: " + id));
        policy.setResponseTimeMinutes(request.getResponseTimeMinutes());
        policy.setResolutionTimeMinutes(request.getResolutionTimeMinutes());
        if (request.getActive() != null) {
            policy.setActive(request.getActive());
        }
        SlaPolicy saved = slaPolicyRepository.save(policy);
        auditLogService.record(getActor(), "SLA_POLICY_UPDATED", "SLA_POLICY", saved.getId(),
                "Updated " + saved.getPriority() + " SLA: resp=" + saved.getResponseTimeMinutes()
                        + "m, res=" + saved.getResolutionTimeMinutes() + "m");
        return mapper.toSlaPolicyResponse(saved);
    }

    private User getActor() {
        return userRepository.findById(securityUtils.getCurrentUserId()).orElse(null);
    }
}
