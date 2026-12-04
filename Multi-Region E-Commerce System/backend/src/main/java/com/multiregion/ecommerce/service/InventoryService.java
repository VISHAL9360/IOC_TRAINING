package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.InventoryDtos.*;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.entity.RegionalInventory;
import com.multiregion.ecommerce.exception.BusinessRuleException;
import com.multiregion.ecommerce.exception.ResourceNotFoundException;
import com.multiregion.ecommerce.repository.RegionalInventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class InventoryService {

    private final RegionalInventoryRepository inventoryRepository;
    private final PricingService pricingService;
    private final AuditLogService auditLogService;

    public InventoryService(
            RegionalInventoryRepository inventoryRepository,
            PricingService pricingService,
            AuditLogService auditLogService) {
        this.inventoryRepository = inventoryRepository;
        this.pricingService = pricingService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<InventoryDto> listInventory(String regionCode, boolean lowStockOnly) {
        List<RegionalInventory> rows;
        if (lowStockOnly) {
            rows = inventoryRepository.findLowStockItems().stream()
                    .filter(ri -> regionCode == null || regionCode.isBlank()
                            || ri.getRegion().getRegionCode().equalsIgnoreCase(regionCode.trim()))
                    .toList();
        } else if (regionCode != null && !regionCode.isBlank()) {
            rows = inventoryRepository.findAllByRegionCode(regionCode.trim());
        } else {
            rows = inventoryRepository.findAllWithDetails();
        }
        return rows.stream().map(this::toDto).toList();
    }

    @Transactional
    public InventoryDto updateInventory(Long actorId, Long inventoryId, InventoryUpdateRequest request) {
        RegionalInventory inv = inventoryRepository.findById(inventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record not found: " + inventoryId));
        if (request.stockQuantity() < inv.getReservedQuantity()) {
            throw new BusinessRuleException("Stock quantity cannot be less than reserved quantity (" + inv.getReservedQuantity() + ")");
        }
        inv.setStockQuantity(request.stockQuantity());
        inv.setReorderThreshold(request.reorderThreshold());
        inv.setLocalPriceOverride(request.localPriceOverride());
        RegionalInventory saved = inventoryRepository.save(inv);

        auditLogService.log(actorId, "INVENTORY_UPDATED", "REGIONAL_INVENTORY", saved.getId(),
                String.format("%s @ %s stock=%d override=%s",
                        saved.getProduct().getSku(), saved.getRegion().getRegionCode(),
                        saved.getStockQuantity(), saved.getLocalPriceOverride()));
        return toDto(saved);
    }

    public InventoryDto toDto(RegionalInventory inv) {
        Region r = inv.getRegion();
        int available = inv.getAvailableQuantity();
        BigDecimal effectivePrice = pricingService.calculateRegionalUnitPrice(inv.getProduct(), r, inv);
        return new InventoryDto(
                inv.getId(),
                inv.getProduct().getId(),
                inv.getProduct().getSku(),
                inv.getProduct().getName(),
                r.getId(),
                r.getRegionCode(),
                r.getWarehouseCode(),
                r.getCurrencyCode(),
                r.getCurrencySymbol(),
                inv.getStockQuantity(),
                inv.getReservedQuantity(),
                available,
                inv.getReorderThreshold(),
                available <= inv.getReorderThreshold(),
                inv.getLocalPriceOverride(),
                effectivePrice,
                inv.getUpdatedAt());
    }
}
