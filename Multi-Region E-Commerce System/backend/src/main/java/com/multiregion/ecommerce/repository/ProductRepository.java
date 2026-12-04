package com.multiregion.ecommerce.repository;

import com.multiregion.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySlugIgnoreCase(String slug);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.category c
        WHERE (:activeOnly = false OR p.active = true)
          AND (:categoryId IS NULL OR c.id = :categoryId)
          AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY p.id ASC
        """)
    List<Product> searchProducts(
            @Param("categoryId") Long categoryId,
            @Param("search") String search,
            @Param("activeOnly") boolean activeOnly);
}
