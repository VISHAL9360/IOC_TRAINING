package com.multiregion.ecommerce.controller;

import com.multiregion.ecommerce.dto.CartDtos.*;
import com.multiregion.ecommerce.security.UserPrincipal;
import com.multiregion.ecommerce.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartSummaryDto> getCart(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "US-EAST") String regionCode) {
        return ResponseEntity.ok(cartService.getCart(principal.getId(), regionCode));
    }

    @PostMapping("/items")
    public ResponseEntity<CartSummaryDto> addItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CartAddRequest request) {
        return ResponseEntity.ok(cartService.addItem(principal.getId(), request));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<CartSummaryDto> updateQuantity(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CartUpdateRequest request) {
        return ResponseEntity.ok(cartService.updateQuantity(principal.getId(), id, request));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<CartSummaryDto> removeItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(cartService.removeItem(principal.getId(), id));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "US-EAST") String regionCode) {
        cartService.clearRegionCart(principal.getId(), regionCode);
        return ResponseEntity.noContent().build();
    }
}
