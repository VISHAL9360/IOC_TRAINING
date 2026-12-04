package com.multiregion.ecommerce.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public class CatalogDtos {

    public record CategoryDto(
            Long id,
            String name,
            String slug,
            String description,
            Boolean active
    ) {}

    public record CategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 120) String slug,
            String description,
            Boolean active
    ) {}

    public record ProductRegionAvailabilityDto(
            String regionCode,
            String regionName,
            String warehouseCode,
            String warehouseCity,
            String currencyCode,
            String currencySymbol,
            BigDecimal regionalPrice,
            int availableQuantity,
            boolean lowStock
    ) {}

    public record ProductDto(
            Long id,
            String sku,
            String name,
            String slug,
            String brand,
            String description,
            BigDecimal basePriceUsd,
            String imageUrl,
            Long categoryId,
            String categoryName,
            Boolean active,
            String activeRegionCode,
            String currencyCode,
            String currencySymbol,
            BigDecimal displayPrice,
            boolean priceOverridden,
            int regionalAvailableStock,
            boolean lowStock,
            String warehouseCode,
            int estimatedDeliveryDays,
            List<ProductRegionAvailabilityDto> regionalAvailability
    ) {}

    public record ProductRequest(
            @NotBlank @Size(max = 40) String sku,
            @NotBlank @Size(max = 180) String name,
            @Size(max = 200) String slug,
            @NotBlank @Size(max = 100) String brand,
            @NotBlank String description,
            @NotNull @DecimalMin("0.01") BigDecimal basePriceUsd,
            @Size(max = 500) String imageUrl,
            @NotNull Long categoryId,
            Boolean active
    ) {}
}
