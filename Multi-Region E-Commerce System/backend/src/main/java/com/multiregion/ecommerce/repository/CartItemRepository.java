package com.multiregion.ecommerce.repository;

import com.multiregion.ecommerce.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    @Query("SELECT ci FROM CartItem ci JOIN FETCH ci.product p JOIN FETCH p.category WHERE ci.user.id = :userId AND ci.region.id = :regionId ORDER BY ci.createdAt ASC")
    List<CartItem> findByUserIdAndRegionIdWithProduct(@Param("userId") Long userId, @Param("regionId") Long regionId);

    Optional<CartItem> findByUserIdAndProductIdAndRegionId(Long userId, Long productId, Long regionId);

    void deleteByUserIdAndRegionId(Long userId, Long regionId);
}
