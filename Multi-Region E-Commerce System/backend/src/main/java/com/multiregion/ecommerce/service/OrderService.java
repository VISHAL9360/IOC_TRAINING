package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.OrderDtos.*;
import com.multiregion.ecommerce.entity.*;
import com.multiregion.ecommerce.enums.OrderStatus;
import com.multiregion.ecommerce.enums.PaymentStatus;
import com.multiregion.ecommerce.exception.BusinessRuleException;
import com.multiregion.ecommerce.exception.ResourceNotFoundException;
import com.multiregion.ecommerce.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderService {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.PACKED, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CartItemRepository cartItemRepository;
    private final RegionalInventoryRepository inventoryRepository;
    private final RegionRepository regionRepository;
    private final UserRepository userRepository;
    private final PricingService pricingService;
    private final AuditLogService auditLogService;

    public OrderService(
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            CartItemRepository cartItemRepository,
            RegionalInventoryRepository inventoryRepository,
            RegionRepository regionRepository,
            UserRepository userRepository,
            PricingService pricingService,
            AuditLogService auditLogService) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.cartItemRepository = cartItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.regionRepository = regionRepository;
        this.userRepository = userRepository;
        this.pricingService = pricingService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public OrderDto checkout(Long userId, CheckoutRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Region region = regionRepository.findByRegionCodeIgnoreCase(request.regionCode().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + request.regionCode()));
        if (!Boolean.TRUE.equals(region.getActive())) {
            throw new BusinessRuleException("Region " + region.getRegionCode() + " is currently inactive");
        }

        List<CartItem> cartItems = cartItemRepository.findByUserIdAndRegionIdWithProduct(userId, region.getId());
        if (cartItems.isEmpty()) {
            throw new BusinessRuleException("Your cart is empty for region " + region.getRegionCode());
        }

        Order order = new Order();
        order.setOrderNumber("ORD-TMP-" + UUID.randomUUID().toString().substring(0, 12));
        order.setUser(user);
        order.setRegion(region);
        order.setRegionCode(region.getRegionCode());
        order.setCurrencyCode(region.getCurrencyCode());
        order.setCurrencySymbol(region.getCurrencySymbol());
        order.setExchangeRateApplied(region.getExchangeRateFromUsd());
        order.setTaxRatePercent(region.getTaxRatePercent());
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentMethod(request.paymentMethod());
        order.setPaymentStatus(PaymentStatus.CAPTURED);
        order.setShippingName(request.shippingName().trim());
        order.setShippingAddress(request.shippingAddress().trim());
        order.setShippingCity(request.shippingCity().trim());
        order.setShippingPostalCode(request.shippingPostalCode().trim());
        order.setShippingPhone(request.shippingPhone().trim());
        order.setFulfillmentWarehouse(region.getWarehouseCode());
        order.setNotes(request.notes());

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem ci : cartItems) {
            Product product = ci.getProduct();
            RegionalInventory inv = inventoryRepository.findByProductIdAndRegionId(product.getId(), region.getId())
                    .orElseThrow(() -> new BusinessRuleException("Product " + product.getSku() + " is not stocked in " + region.getRegionCode()));

            if (ci.getQuantity() > inv.getAvailableQuantity()) {
                throw new BusinessRuleException(String.format(
                        "Insufficient stock for %s in %s (requested %d, available %d)",
                        product.getName(), region.getWarehouseCode(), ci.getQuantity(), inv.getAvailableQuantity()));
            }

            inv.setStockQuantity(inv.getStockQuantity() - ci.getQuantity());
            inventoryRepository.save(inv);

            BigDecimal unitPrice = pricingService.calculateRegionalUnitPrice(product, region, inv);
            BigDecimal lineTotal = pricingService.scaleMoney(unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity())), region.getCurrencyCode());

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setProductSku(product.getSku());
            item.setProductName(product.getName());
            item.setQuantity(ci.getQuantity());
            item.setUnitPrice(unitPrice);
            item.setLineTotal(lineTotal);
            order.getItems().add(item);

            subtotal = subtotal.add(lineTotal);
        }

        subtotal = pricingService.scaleMoney(subtotal, region.getCurrencyCode());
        BigDecimal tax = pricingService.calculateTax(subtotal, region.getTaxRatePercent(), region.getCurrencyCode());
        BigDecimal shipping = pricingService.scaleMoney(region.getShippingBaseFee(), region.getCurrencyCode());
        BigDecimal total = pricingService.scaleMoney(subtotal.add(tax).add(shipping), region.getCurrencyCode());
        BigDecimal totalUsd = pricingService.convertToUsd(total, region.getExchangeRateFromUsd());

        order.setSubtotalAmount(subtotal);
        order.setTaxAmount(tax);
        order.setShippingAmount(shipping);
        order.setTotalAmount(total);
        order.setTotalAmountUsd(totalUsd);

        Order saved = orderRepository.saveAndFlush(order);
        saved.setOrderNumber(String.format("ORD-%d-%05d", LocalDate.now().getYear(), saved.getId()));
        saved = orderRepository.save(saved);

        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(saved);
        history.setOldStatus(null);
        history.setNewStatus(OrderStatus.PENDING);
        history.setChangedBy(user);
        history.setRemarks("Order placed in " + region.getRegionCode() + " (" + region.getCurrencyCode() + ")");
        historyRepository.save(history);

        cartItemRepository.deleteByUserIdAndRegionId(userId, region.getId());
        auditLogService.log(userId, "ORDER_PLACED", "ORDER", saved.getId(),
                "Placed " + saved.getOrderNumber() + " total=" + saved.getCurrencySymbol() + saved.getTotalAmount());

        return getOrderById(saved.getId(), userId, true);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> listMyOrders(Long userId) {
        return orderRepository.findByUserIdWithDetails(userId).stream()
                .map(o -> toDto(o, historyRepository.findByOrderIdWithUser(o.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderDto> listAllOrders(String regionCode, OrderStatus status) {
        String normalizedRegion = (regionCode == null || regionCode.isBlank()) ? null : regionCode.trim().toUpperCase();
        return orderRepository.findFilteredWithDetails(normalizedRegion, status).stream()
                .map(o -> toDto(o, historyRepository.findByOrderIdWithUser(o.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderById(Long orderId, Long requesterId, boolean isPrivileged) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (!isPrivileged && !order.getUser().getId().equals(requesterId)) {
            throw new BusinessRuleException("You do not have access to this order");
        }
        return toDto(order, historyRepository.findByOrderIdWithUser(order.getId()));
    }

    @Transactional
    public OrderDto updateOrderStatus(Long actorId, Long orderId, OrderStatusUpdateRequest request) {
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        OrderStatus current = order.getStatus();
        OrderStatus next = request.newStatus();
        if (!ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()).contains(next)) {
            throw new BusinessRuleException("Invalid status transition from " + current + " to " + next);
        }

        if (next == OrderStatus.CANCELLED) {
            restoreInventory(order);
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }
        if (request.trackingNumber() != null && !request.trackingNumber().isBlank()) {
            order.setTrackingNumber(request.trackingNumber().trim());
        }
        order.setStatus(next);
        Order saved = orderRepository.save(order);

        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(saved);
        history.setOldStatus(current);
        history.setNewStatus(next);
        history.setChangedBy(actor);
        history.setRemarks(request.remarks() != null && !request.remarks().isBlank()
                ? request.remarks().trim()
                : "Status updated to " + next);
        historyRepository.save(history);

        auditLogService.log(actorId, "ORDER_STATUS_UPDATED", "ORDER", saved.getId(),
                saved.getOrderNumber() + ": " + current + " -> " + next);
        return toDto(saved, historyRepository.findByOrderIdWithUser(saved.getId()));
    }

    @Transactional
    public OrderDto cancelMyOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (!order.getUser().getId().equals(userId)) {
            throw new BusinessRuleException("You can only cancel your own orders");
        }
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BusinessRuleException("Only PENDING or CONFIRMED orders can be cancelled");
        }
        return updateOrderStatus(userId, orderId, new OrderStatusUpdateRequest(OrderStatus.CANCELLED, null, "Cancelled by customer"));
    }

    private void restoreInventory(Order order) {
        for (OrderItem item : order.getItems()) {
            inventoryRepository.findByProductIdAndRegionId(item.getProduct().getId(), order.getRegion().getId())
                    .ifPresent(inv -> {
                        inv.setStockQuantity(inv.getStockQuantity() + item.getQuantity());
                        inventoryRepository.save(inv);
                    });
        }
    }

    private OrderDto toDto(Order o, List<OrderStatusHistory> history) {
        List<OrderItemDto> itemDtos = o.getItems().stream()
                .map(i -> new OrderItemDto(
                        i.getId(),
                        i.getProduct().getId(),
                        i.getProductSku(),
                        i.getProductName(),
                        i.getQuantity(),
                        i.getUnitPrice(),
                        i.getLineTotal()))
                .toList();

        List<OrderHistoryDto> historyDtos = history.stream()
                .map(h -> new OrderHistoryDto(
                        h.getId(),
                        h.getOldStatus(),
                        h.getNewStatus(),
                        h.getChangedBy().getFullName(),
                        h.getRemarks(),
                        h.getChangedAt()))
                .toList();

        return new OrderDto(
                o.getId(),
                o.getOrderNumber(),
                o.getUser().getId(),
                o.getUser().getFullName(),
                o.getUser().getEmail(),
                o.getRegionCode(),
                o.getCurrencyCode(),
                o.getCurrencySymbol(),
                o.getExchangeRateApplied(),
                o.getTaxRatePercent(),
                o.getSubtotalAmount(),
                o.getTaxAmount(),
                o.getShippingAmount(),
                o.getTotalAmount(),
                o.getTotalAmountUsd(),
                o.getStatus(),
                o.getPaymentMethod(),
                o.getPaymentStatus(),
                o.getShippingName(),
                o.getShippingAddress(),
                o.getShippingCity(),
                o.getShippingPostalCode(),
                o.getShippingPhone(),
                o.getTrackingNumber(),
                o.getFulfillmentWarehouse(),
                o.getNotes(),
                o.getCreatedAt(),
                o.getUpdatedAt(),
                itemDtos,
                historyDtos);
    }
}
