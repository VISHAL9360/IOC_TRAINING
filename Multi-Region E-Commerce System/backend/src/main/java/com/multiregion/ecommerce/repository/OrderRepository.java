package com.multiregion.ecommerce.repository;

import com.multiregion.ecommerce.entity.Order;
import com.multiregion.ecommerce.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items JOIN FETCH o.user JOIN FETCH o.region WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
    List<Order> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items JOIN FETCH o.user JOIN FETCH o.region WHERE (:regionCode IS NULL OR o.regionCode = :regionCode) AND (:status IS NULL OR o.status = :status) ORDER BY o.createdAt DESC")
    List<Order> findFilteredWithDetails(@Param("regionCode") String regionCode, @Param("status") OrderStatus status);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items JOIN FETCH o.user JOIN FETCH o.region WHERE o.id = :id")
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.status <> :excludedStatus")
    List<Order> findAllByStatusNot(@Param("excludedStatus") OrderStatus excludedStatus);
}
