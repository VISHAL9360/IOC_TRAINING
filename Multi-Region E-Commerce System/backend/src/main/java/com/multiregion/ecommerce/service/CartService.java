package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.CartDtos.*;
import com.multiregion.ecommerce.entity.CartItem;
import com.multiregion.ecommerce.entity.Product;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.entity.RegionalInventory;
import com.multiregion.ecommerce.entity.User;
import com.multiregion.ecommerce.exception.BusinessRuleException;
import com.multiregion.ecommerce.exception.ResourceNotFoundException;
import com.multiregion.ecommerce.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final RegionRepository regionRepository;
    private final RegionalInventoryRepository inventoryRepository;
    private final PricingService pricingService;

    public CartService(
            CartItemRepository cartItemRepository,
            UserRepository userRepository,
            ProductRepository productRepository,
            RegionRepository regionRepository,
            RegionalInventoryRepository inventoryRepository,
            PricingService pricingService) {
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.regionRepository = regionRepository;
        this.inventoryRepository = inventoryRepository;
        this.pricingService = pricingService;
    }

    @Transactional(readOnly = true)
    public CartSummaryDto getCart(Long userId, String regionCode) {
        Region region = resolveRegion(regionCode);
        List<CartItem> items = cartItemRepository.findByUserIdAndRegionIdWithProduct(userId, region.getId());
        return buildSummary(region, items);
    }

    @Transactional
    public CartSummaryDto addItem(Long userId, CartAddRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Region region = resolveRegion(request.regionCode());
        if (!Boolean.TRUE.equals(region.getActive())) {
            throw new BusinessRuleException("Region " + region.getRegionCode() + " is not currently active");
        }
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.productId()));
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new BusinessRuleException("Product is no longer available");
        }

        RegionalInventory inv = inventoryRepository.findByProductIdAndRegionId(product.getId(), region.getId())
                .orElseThrow(() -> new BusinessRuleException("Product is not stocked in region " + region.getRegionCode()));

        CartItem cartItem = cartItemRepository.findByUserIdAndProductIdAndRegionId(userId, product.getId(), region.getId())
                .orElse(null);

        int newQty = request.quantity() + (cartItem != null ? cartItem.getQuantity() : 0);
        if (newQty > inv.getAvailableQuantity()) {
            throw new BusinessRuleException("Only " + inv.getAvailableQuantity() + " unit(s) available in " + region.getWarehouseCode());
        }

        if (cartItem == null) {
            cartItem = new CartItem();
            cartItem.setUser(user);
            cartItem.setProduct(product);
            cartItem.setRegion(region);
        }
        cartItem.setQuantity(newQty);
        cartItemRepository.save(cartItem);
        return getCart(userId, region.getRegionCode());
    }

    @Transactional
    public CartSummaryDto updateQuantity(Long userId, Long cartItemId, CartUpdateRequest request) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (!item.getUser().getId().equals(userId)) {
            throw new BusinessRuleException("You cannot modify another user's cart item");
        }
        RegionalInventory inv = inventoryRepository.findByProductIdAndRegionId(item.getProduct().getId(), item.getRegion().getId())
                .orElseThrow(() -> new BusinessRuleException("Regional inventory unavailable"));
        if (request.quantity() > inv.getAvailableQuantity()) {
            throw new BusinessRuleException("Requested quantity exceeds available warehouse stock (" + inv.getAvailableQuantity() + ")");
        }
        item.setQuantity(request.quantity());
        cartItemRepository.save(item);
        return getCart(userId, item.getRegion().getRegionCode());
    }

    @Transactional
    public CartSummaryDto removeItem(Long userId, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (!item.getUser().getId().equals(userId)) {
            throw new BusinessRuleException("You cannot remove another user's cart item");
        }
        String regionCode = item.getRegion().getRegionCode();
        cartItemRepository.delete(item);
        return getCart(userId, regionCode);
    }

    @Transactional
    public void clearRegionCart(Long userId, String regionCode) {
        Region region = resolveRegion(regionCode);
        cartItemRepository.deleteByUserIdAndRegionId(userId, region.getId());
    }

    private Region resolveRegion(String regionCode) {
        String code = (regionCode == null || regionCode.isBlank()) ? "US-EAST" : regionCode.trim();
        return regionRepository.findByRegionCodeIgnoreCase(code)
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + code));
    }

    private CartSummaryDto buildSummary(Region region, List<CartItem> items) {
        List<CartItemDto> itemDtos = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalCount = 0;

        for (CartItem ci : items) {
            Product product = ci.getProduct();
            RegionalInventory inv = inventoryRepository.findByProductIdAndRegionId(product.getId(), region.getId()).orElse(null);
            BigDecimal unitPrice = pricingService.calculateRegionalUnitPrice(product, region, inv);
            BigDecimal lineTotal = pricingService.scaleMoney(unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity())), region.getCurrencyCode());
            int available = inv != null ? inv.getAvailableQuantity() : 0;

            itemDtos.add(new CartItemDto(
                    ci.getId(),
                    product.getId(),
                    product.getSku(),
                    product.getName(),
                    product.getBrand(),
                    ci.getQuantity(),
                    unitPrice,
                    lineTotal,
                    available));

            subtotal = subtotal.add(lineTotal);
            totalCount += ci.getQuantity();
        }

        subtotal = pricingService.scaleMoney(subtotal, region.getCurrencyCode());
        BigDecimal taxAmount = pricingService.calculateTax(subtotal, region.getTaxRatePercent(), region.getCurrencyCode());
        BigDecimal shippingAmount = items.isEmpty()
                ? pricingService.scaleMoney(BigDecimal.ZERO, region.getCurrencyCode())
                : pricingService.scaleMoney(region.getShippingBaseFee(), region.getCurrencyCode());
        BigDecimal totalAmount = pricingService.scaleMoney(subtotal.add(taxAmount).add(shippingAmount), region.getCurrencyCode());
        BigDecimal totalUsd = pricingService.convertToUsd(totalAmount, region.getExchangeRateFromUsd());

        return new CartSummaryDto(
                region.getRegionCode(),
                region.getName(),
                region.getCurrencyCode(),
                region.getCurrencySymbol(),
                region.getTaxRatePercent(),
                subtotal,
                taxAmount,
                shippingAmount,
                totalAmount,
                totalUsd,
                totalCount,
                itemDtos);
    }
}
