package com.srms.repository;

import com.srms.entity.Subcategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubcategoryRepository extends JpaRepository<Subcategory, Long> {
    List<Subcategory> findByCategoryIdOrderByNameAsc(Long categoryId);
    List<Subcategory> findByCategoryIdAndActiveTrueOrderByNameAsc(Long categoryId);
    boolean existsByCategoryIdAndNameIgnoreCase(Long categoryId, String name);
}
