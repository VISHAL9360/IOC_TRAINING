package com.srms.dto;

import com.srms.enums.Priority;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public class CategoryDto {

    public static class SubcategoryResponse {
        private Long id;
        private Long categoryId;
        private String name;
        private String description;
        private Boolean active;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    public static class CategoryResponse {
        private Long id;
        private String name;
        private String description;
        private Boolean active;
        private Long defaultSlaPolicyId;
        private Priority defaultSlaPriority;
        private Integer defaultResolutionMinutes;
        private List<SubcategoryResponse> subcategories;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
        public Long getDefaultSlaPolicyId() { return defaultSlaPolicyId; }
        public void setDefaultSlaPolicyId(Long defaultSlaPolicyId) { this.defaultSlaPolicyId = defaultSlaPolicyId; }
        public Priority getDefaultSlaPriority() { return defaultSlaPriority; }
        public void setDefaultSlaPriority(Priority defaultSlaPriority) { this.defaultSlaPriority = defaultSlaPriority; }
        public Integer getDefaultResolutionMinutes() { return defaultResolutionMinutes; }
        public void setDefaultResolutionMinutes(Integer defaultResolutionMinutes) { this.defaultResolutionMinutes = defaultResolutionMinutes; }
        public List<SubcategoryResponse> getSubcategories() { return subcategories; }
        public void setSubcategories(List<SubcategoryResponse> subcategories) { this.subcategories = subcategories; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class CategoryRequest {
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 100)
        private String name;

        @Size(max = 1000)
        private String description;

        private Boolean active = true;
        private Long defaultSlaPolicyId;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
        public Long getDefaultSlaPolicyId() { return defaultSlaPolicyId; }
        public void setDefaultSlaPolicyId(Long defaultSlaPolicyId) { this.defaultSlaPolicyId = defaultSlaPolicyId; }
    }

    public static class SubcategoryRequest {
        @NotBlank(message = "Subcategory name is required")
        @Size(min = 2, max = 100)
        private String name;

        @Size(max = 500)
        private String description;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class SlaPolicyResponse {
        private Long id;
        private Priority priority;
        private Integer responseTimeMinutes;
        private Integer resolutionTimeMinutes;
        private Boolean active;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }
        public Integer getResponseTimeMinutes() { return responseTimeMinutes; }
        public void setResponseTimeMinutes(Integer responseTimeMinutes) { this.responseTimeMinutes = responseTimeMinutes; }
        public Integer getResolutionTimeMinutes() { return resolutionTimeMinutes; }
        public void setResolutionTimeMinutes(Integer resolutionTimeMinutes) { this.resolutionTimeMinutes = resolutionTimeMinutes; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    public static class UpdateSlaPolicyRequest {
        @NotNull
        @Min(value = 1, message = "Response time must be at least 1 minute")
        private Integer responseTimeMinutes;

        @NotNull
        @Min(value = 5, message = "Resolution time must be at least 5 minutes")
        private Integer resolutionTimeMinutes;

        private Boolean active = true;

        public Integer getResponseTimeMinutes() { return responseTimeMinutes; }
        public void setResponseTimeMinutes(Integer responseTimeMinutes) { this.responseTimeMinutes = responseTimeMinutes; }
        public Integer getResolutionTimeMinutes() { return resolutionTimeMinutes; }
        public void setResolutionTimeMinutes(Integer resolutionTimeMinutes) { this.resolutionTimeMinutes = resolutionTimeMinutes; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }
}
