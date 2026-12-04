package com.multiregion.ecommerce.repository;

import com.multiregion.ecommerce.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RegionRepository extends JpaRepository<Region, Long> {
    Optional<Region> findByRegionCodeIgnoreCase(String regionCode);
    boolean existsByRegionCodeIgnoreCase(String regionCode);
    List<Region> findByActiveTrueOrderByRegionCodeAsc();
    List<Region> findAllByOrderByRegionCodeAsc();
}
