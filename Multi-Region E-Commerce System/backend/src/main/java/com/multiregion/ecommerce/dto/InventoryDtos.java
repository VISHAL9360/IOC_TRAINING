package com.multiregion.ecommerce.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class InventoryDtos {

    public record InventoryDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            Long regionId,
            String regionCode,
            String warehouseCode,
            String currencyCode,
            String currencySymbol,
            Integer stockQuantity,
            Integer reservedQuantity,
            Integer availableQuantity,
            Integer reorderThreshold,
            boolean lowStock,
            BigDecimal localPriceOverride,
            BigDecimal effectiveRegionalPrice,
            LocalDateTime updatedAt
    ) {}

    public record InventoryUpdateRequest(
            @NotNull @Min(0) Integer stockQuantity,
            @NotNull @Min(0) Integer reorderThreshold,
            @DecimalMin("0.01") BigDecimal localPriceOverride
    ) {}
}
