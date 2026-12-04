package com.multiregion.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AnalyticsDtos {

    public record RegionSalesDto(
            String regionCode,
            String currencyCode,
            String currencySymbol,
            long orderCount,
            BigDecimal localRevenue,
            BigDecimal usdRevenue
    ) {}

    public record StatusCountDto(
            String status,
            long count
    ) {}

    public record TopProductDto(
            Long productId,
            String productSku,
            String productName,
            long unitsSold,
            BigDecimal usdRevenueEstimate
    ) {}

    public record AnalyticsDashboardDto(
            long totalOrders,
            long activeRegions,
            long totalProducts,
            long lowStockCount,
            BigDecimal totalRevenueUsd,
            List<RegionSalesDto> salesByRegion,
            List<StatusCountDto> ordersByStatus,
            List<TopProductDto> topProducts,
            List<InventoryDtos.InventoryDto> lowStockAlerts
    ) {}

    public record AuditLogDto(
            Long id,
            String actorEmail,
            String action,
            String entityType,
            Long entityId,
            String details,
            LocalDateTime createdAt
    ) {}
}
