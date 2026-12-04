package com.multiregion.ecommerce.repository;

import com.multiregion.ecommerce.entity.RegionalInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RegionalInventoryRepository extends JpaRepository<RegionalInventory, Long> {
    Optional<RegionalInventory> findByProductIdAndRegionId(Long productId, Long regionId);

    @Query("SELECT ri FROM RegionalInventory ri JOIN FETCH ri.region r JOIN FETCH ri.product p WHERE r.regionCode = :regionCode ORDER BY p.name ASC")
    List<RegionalInventory> findAllByRegionCode(@Param("regionCode") String regionCode);

    @Query("SELECT ri FROM RegionalInventory ri JOIN FETCH ri.region r JOIN FETCH ri.product p WHERE p.id = :productId ORDER BY r.regionCode ASC")
    List<RegionalInventory> findAllByProductId(@Param("productId") Long productId);

    @Query("SELECT ri FROM RegionalInventory ri JOIN FETCH ri.region r JOIN FETCH ri.product p ORDER BY r.regionCode ASC, p.name ASC")
    List<RegionalInventory> findAllWithDetails();

    @Query("SELECT ri FROM RegionalInventory ri JOIN FETCH ri.region r JOIN FETCH ri.product p WHERE (ri.stockQuantity - ri.reservedQuantity) <= ri.reorderThreshold ORDER BY (ri.stockQuantity - ri.reservedQuantity) ASC")
    List<RegionalInventory> findLowStockItems();
}
