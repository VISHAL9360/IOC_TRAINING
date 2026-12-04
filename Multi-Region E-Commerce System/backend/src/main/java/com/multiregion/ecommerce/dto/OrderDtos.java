package com.multiregion.ecommerce.dto;

import com.multiregion.ecommerce.enums.OrderStatus;
import com.multiregion.ecommerce.enums.PaymentMethod;
import com.multiregion.ecommerce.enums.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDtos {

    public record CheckoutRequest(
            @NotBlank String regionCode,
            @NotNull PaymentMethod paymentMethod,
            @NotBlank @Size(max = 120) String shippingName,
            @NotBlank @Size(max = 300) String shippingAddress,
            @NotBlank @Size(max = 100) String shippingCity,
            @NotBlank @Size(max = 30) String shippingPostalCode,
            @NotBlank @Size(max = 30) String shippingPhone,
            @Size(max = 500) String notes
    ) {}

    public record OrderStatusUpdateRequest(
            @NotNull OrderStatus newStatus,
            @Size(max = 60) String trackingNumber,
            @Size(max = 500) String remarks
    ) {}

    public record OrderItemDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public record OrderHistoryDto(
            Long id,
            OrderStatus oldStatus,
            OrderStatus newStatus,
            String changedByName,
            String remarks,
            LocalDateTime changedAt
    ) {}

    public record OrderDto(
            Long id,
            String orderNumber,
            Long customerId,
            String customerName,
            String customerEmail,
            String regionCode,
            String currencyCode,
            String currencySymbol,
            BigDecimal exchangeRateApplied,
            BigDecimal taxRatePercent,
            BigDecimal subtotalAmount,
            BigDecimal taxAmount,
            BigDecimal shippingAmount,
            BigDecimal totalAmount,
            BigDecimal totalAmountUsd,
            OrderStatus status,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            String shippingName,
            String shippingAddress,
            String shippingCity,
            String shippingPostalCode,
            String shippingPhone,
            String trackingNumber,
            String fulfillmentWarehouse,
            String notes,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<OrderItemDto> items,
            List<OrderHistoryDto> statusHistory
    ) {}
}
