package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.RegionDtos.*;
import com.multiregion.ecommerce.entity.Product;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.entity.RegionalInventory;
import com.multiregion.ecommerce.exception.DuplicateResourceException;
import com.multiregion.ecommerce.exception.ResourceNotFoundException;
import com.multiregion.ecommerce.repository.ProductRepository;
import com.multiregion.ecommerce.repository.RegionRepository;
import com.multiregion.ecommerce.repository.RegionalInventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RegionService {

    private final RegionRepository regionRepository;
    private final ProductRepository productRepository;
    private final RegionalInventoryRepository inventoryRepository;
    private final AuditLogService auditLogService;

    public RegionService(
            RegionRepository regionRepository,
            ProductRepository productRepository,
            RegionalInventoryRepository inventoryRepository,
            AuditLogService auditLogService) {
        this.regionRepository = regionRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<RegionDto> listRegions(boolean activeOnly) {
        List<Region> regions = activeOnly
                ? regionRepository.findByActiveTrueOrderByRegionCodeAsc()
                : regionRepository.findAllByOrderByRegionCodeAsc();
        return regions.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Region getByCodeOrThrow(String regionCode) {
        return regionRepository.findByRegionCodeIgnoreCase(regionCode)
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + regionCode));
    }

    @Transactional
    public RegionDto createRegion(Long actorId, RegionRequest request) {
        String code = request.regionCode().trim().toUpperCase();
        if (regionRepository.existsByRegionCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Region code already exists: " + code);
        }
        Region region = new Region();
        applyRequest(region, request, code);
        Region saved = regionRepository.save(region);

        // Ensure every existing product has an inventory record for the new region
        for (Product product : productRepository.findAll()) {
            RegionalInventory inv = new RegionalInventory();
            inv.setProduct(product);
            inv.setRegion(saved);
            inv.setStockQuantity(0);
            inv.setReservedQuantity(0);
            inv.setReorderThreshold(10);
            inventoryRepository.save(inv);
        }
        auditLogService.log(actorId, "REGION_CREATED", "REGION", saved.getId(), "Created region " + saved.getRegionCode());
        return toDto(saved);
    }

    @Transactional
    public RegionDto updateRegion(Long actorId, Long id, RegionRequest request) {
        Region region = regionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + id));
        String code = request.regionCode().trim().toUpperCase();
        if (!region.getRegionCode().equalsIgnoreCase(code) && regionRepository.existsByRegionCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Region code already exists: " + code);
        }
        applyRequest(region, request, code);
        Region saved = regionRepository.save(region);
        auditLogService.log(actorId, "REGION_UPDATED", "REGION", saved.getId(), "Updated tax/FX/shipping for " + saved.getRegionCode());
        return toDto(saved);
    }

    private void applyRequest(Region region, RegionRequest request, String normalizedCode) {
        region.setRegionCode(normalizedCode);
        region.setName(request.name().trim());
        region.setCurrencyCode(request.currencyCode().trim().toUpperCase());
        region.setCurrencySymbol(request.currencySymbol().trim());
        region.setExchangeRateFromUsd(request.exchangeRateFromUsd());
        region.setTaxRatePercent(request.taxRatePercent());
        region.setShippingBaseFee(request.shippingBaseFee());
        region.setEstimatedDeliveryDays(request.estimatedDeliveryDays());
        region.setWarehouseCode(request.warehouseCode().trim().toUpperCase());
        region.setWarehouseCity(request.warehouseCity().trim());
        region.setActive(request.active() == null || request.active());
    }

    public RegionDto toDto(Region r) {
        return new RegionDto(
                r.getId(),
                r.getRegionCode(),
                r.getName(),
                r.getCurrencyCode(),
                r.getCurrencySymbol(),
                r.getExchangeRateFromUsd(),
                r.getTaxRatePercent(),
                r.getShippingBaseFee(),
                r.getEstimatedDeliveryDays(),
                r.getWarehouseCode(),
                r.getWarehouseCity(),
                r.getActive());
    }
}
