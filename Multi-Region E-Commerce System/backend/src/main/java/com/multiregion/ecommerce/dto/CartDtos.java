package com.multiregion.ecommerce.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public class CartDtos {

    public record CartAddRequest(
            @NotNull Long productId,
            @NotBlank String regionCode,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record CartUpdateRequest(
            @NotNull @Min(1) Integer quantity
    ) {}

    public record CartItemDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            String brand,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            int availableStock
    ) {}

    public record CartSummaryDto(
            String regionCode,
            String regionName,
            String currencyCode,
            String currencySymbol,
            BigDecimal taxRatePercent,
            BigDecimal subtotalAmount,
            BigDecimal taxAmount,
            BigDecimal shippingAmount,
            BigDecimal totalAmount,
            BigDecimal totalAmountUsd,
            int totalItemCount,
            List<CartItemDto> items
    ) {}
}
