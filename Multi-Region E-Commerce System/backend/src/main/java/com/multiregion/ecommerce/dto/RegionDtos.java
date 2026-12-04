package com.multiregion.ecommerce.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class RegionDtos {

    public record RegionDto(
            Long id,
            String regionCode,
            String name,
            String currencyCode,
            String currencySymbol,
            BigDecimal exchangeRateFromUsd,
            BigDecimal taxRatePercent,
            BigDecimal shippingBaseFee,
            Integer estimatedDeliveryDays,
            String warehouseCode,
            String warehouseCity,
            Boolean active
    ) {}

    public record RegionRequest(
            @NotBlank @Size(max = 20) String regionCode,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 10) String currencyCode,
            @NotBlank @Size(max = 8) String currencySymbol,
            @NotNull @DecimalMin("0.0001") BigDecimal exchangeRateFromUsd,
            @NotNull @DecimalMin("0.00") @DecimalMax("50.00") BigDecimal taxRatePercent,
            @NotNull @DecimalMin("0.00") BigDecimal shippingBaseFee,
            @NotNull @Min(1) @Max(60) Integer estimatedDeliveryDays,
            @NotBlank @Size(max = 30) String warehouseCode,
            @NotBlank @Size(max = 100) String warehouseCity,
            Boolean active
    ) {}
}
