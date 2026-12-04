package com.multiregion.ecommerce.controller;

import com.multiregion.ecommerce.dto.OrderDtos.*;
import com.multiregion.ecommerce.enums.OrderStatus;
import com.multiregion.ecommerce.enums.Role;
import com.multiregion.ecommerce.security.UserPrincipal;
import com.multiregion.ecommerce.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderDto> checkout(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.checkout(principal.getId(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderDto>> listMyOrders(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(orderService.listMyOrders(principal.getId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_MANAGER')")
    public ResponseEntity<List<OrderDto>> listAllOrders(
            @RequestParam(required = false) String regionCode,
            @RequestParam(required = false) OrderStatus status) {
        return ResponseEntity.ok(orderService.listAllOrders(regionCode, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDto> getOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        boolean privileged = principal.getRole() == Role.ADMIN || principal.getRole() == Role.REGIONAL_MANAGER;
        return ResponseEntity.ok(orderService.getOrderById(id, principal.getId(), privileged));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_MANAGER')")
    public ResponseEntity<OrderDto> updateOrderStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ResponseEntity.ok(orderService.updateOrderStatus(principal.getId(), id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderDto> cancelMyOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(orderService.cancelMyOrder(principal.getId(), id));
    }
}
