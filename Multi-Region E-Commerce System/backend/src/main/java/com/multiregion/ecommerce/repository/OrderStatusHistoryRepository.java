package com.multiregion.ecommerce.repository;

import com.multiregion.ecommerce.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {
    @Query("SELECT h FROM OrderStatusHistory h JOIN FETCH h.changedBy WHERE h.order.id = :orderId ORDER BY h.changedAt ASC")
    List<OrderStatusHistory> findByOrderIdWithUser(@Param("orderId") Long orderId);
}
