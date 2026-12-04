package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.AnalyticsDtos.*;
import com.multiregion.ecommerce.dto.InventoryDtos.InventoryDto;
import com.multiregion.ecommerce.entity.Order;
import com.multiregion.ecommerce.entity.OrderItem;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.enums.OrderStatus;
import com.multiregion.ecommerce.repository.OrderRepository;
import com.multiregion.ecommerce.repository.ProductRepository;
import com.multiregion.ecommerce.repository.RegionRepository;
import com.multiregion.ecommerce.repository.RegionalInventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class AnalyticsService {

    private final OrderRepository orderRepository;
    private final RegionRepository regionRepository;
    private final ProductRepository productRepository;
    private final RegionalInventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    public AnalyticsService(
            OrderRepository orderRepository,
            RegionRepository regionRepository,
            ProductRepository productRepository,
            RegionalInventoryRepository inventoryRepository,
            InventoryService inventoryService) {
        this.orderRepository = orderRepository;
        this.regionRepository = regionRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional(readOnly = true)
    public AnalyticsDashboardDto getDashboard() {
        List<Order> allOrders = orderRepository.findFilteredWithDetails(null, null);
        List<Region> activeRegions = regionRepository.findByActiveTrueOrderByRegionCodeAsc();
        List<InventoryDto> lowStockAlerts = inventoryRepository.findLowStockItems().stream()
                .map(inventoryService::toDto)
                .toList();

        BigDecimal totalRevenueUsd = BigDecimal.ZERO;
        Map<String, List<Order>> ordersByRegion = new LinkedHashMap<>();
        for (Region r : activeRegions) {
            ordersByRegion.put(r.getRegionCode(), new ArrayList<>());
        }
        Map<OrderStatus, Long> statusCounts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            statusCounts.put(s, 0L);
        }

        Map<Long, ProductAggregate> productStats = new HashMap<>();

        for (Order o : allOrders) {
            statusCounts.merge(o.getStatus(), 1L, Long::sum);
            if (o.getStatus() != OrderStatus.CANCELLED) {
                totalRevenueUsd = totalRevenueUsd.add(o.getTotalAmountUsd());
                ordersByRegion.computeIfAbsent(o.getRegionCode(), k -> new ArrayList<>()).add(o);

                BigDecimal fx = o.getExchangeRateApplied().compareTo(BigDecimal.ZERO) > 0
                        ? o.getExchangeRateApplied() : BigDecimal.ONE;
                for (OrderItem item : o.getItems()) {
                    BigDecimal usdLine = item.getLineTotal().divide(fx, 2, RoundingMode.HALF_UP);
                    productStats.compute(item.getProduct().getId(), (id, existing) -> {
                        if (existing == null) {
                            return new ProductAggregate(id, item.getProductSku(), item.getProductName(), item.getQuantity(), usdLine);
                        }
                        existing.unitsSold += item.getQuantity();
                        existing.usdRevenue = existing.usdRevenue.add(usdLine);
                        return existing;
                    });
                }
            }
        }

        List<RegionSalesDto> regionSales = activeRegions.stream()
                .map(r -> {
                    List<Order> regionOrders = ordersByRegion.getOrDefault(r.getRegionCode(), List.of());
                    BigDecimal localRev = regionOrders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal usdRev = regionOrders.stream().map(Order::getTotalAmountUsd).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new RegionSalesDto(
                            r.getRegionCode(),
                            r.getCurrencyCode(),
                            r.getCurrencySymbol(),
                            regionOrders.size(),
                            localRev.setScale(2, RoundingMode.HALF_UP),
                            usdRev.setScale(2, RoundingMode.HALF_UP));
                })
                .toList();

        List<StatusCountDto> statusList = statusCounts.entrySet().stream()
                .map(e -> new StatusCountDto(e.getKey().name(), e.getValue()))
                .toList();

        List<TopProductDto> topProducts = productStats.values().stream()
                .sorted(Comparator.comparingLong((ProductAggregate a) -> a.unitsSold).reversed())
                .limit(5)
                .map(a -> new TopProductDto(a.productId, a.sku, a.name, a.unitsSold, a.usdRevenue.setScale(2, RoundingMode.HALF_UP)))
                .toList();

        return new AnalyticsDashboardDto(
                allOrders.size(),
                activeRegions.size(),
                productRepository.count(),
                lowStockAlerts.size(),
                totalRevenueUsd.setScale(2, RoundingMode.HALF_UP),
                regionSales,
                statusList,
                topProducts,
                lowStockAlerts);
    }

    private static class ProductAggregate {
        final Long productId;
        final String sku;
        final String name;
        long unitsSold;
        BigDecimal usdRevenue;

        ProductAggregate(Long productId, String sku, String name, long unitsSold, BigDecimal usdRevenue) {
            this.productId = productId;
            this.sku = sku;
            this.name = name;
            this.unitsSold = unitsSold;
            this.usdRevenue = usdRevenue;
        }
    }
}
