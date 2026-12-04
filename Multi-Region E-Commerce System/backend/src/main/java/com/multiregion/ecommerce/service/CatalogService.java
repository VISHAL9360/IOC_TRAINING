package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.CatalogDtos.*;
import com.multiregion.ecommerce.entity.Category;
import com.multiregion.ecommerce.entity.Product;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.entity.RegionalInventory;
import com.multiregion.ecommerce.exception.DuplicateResourceException;
import com.multiregion.ecommerce.exception.ResourceNotFoundException;
import com.multiregion.ecommerce.repository.CategoryRepository;
import com.multiregion.ecommerce.repository.ProductRepository;
import com.multiregion.ecommerce.repository.RegionRepository;
import com.multiregion.ecommerce.repository.RegionalInventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final RegionRepository regionRepository;
    private final RegionalInventoryRepository inventoryRepository;
    private final PricingService pricingService;
    private final AuditLogService auditLogService;

    public CatalogService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            RegionRepository regionRepository,
            RegionalInventoryRepository inventoryRepository,
            PricingService pricingService,
            AuditLogService auditLogService) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.regionRepository = regionRepository;
        this.inventoryRepository = inventoryRepository;
        this.pricingService = pricingService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getActive()))
                .toList();
    }

    @Transactional
    public CategoryDto createCategory(Long actorId, CategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new DuplicateResourceException("Category already exists: " + request.name());
        }
        String slug = toSlug(request.slug() != null && !request.slug().isBlank() ? request.slug() : request.name());
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Category slug already exists: " + slug);
        }
        Category category = new Category();
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setActive(request.active() == null || request.active());
        Category saved = categoryRepository.save(category);
        auditLogService.log(actorId, "CATEGORY_CREATED", "CATEGORY", saved.getId(), "Created category " + saved.getName());
        return new CategoryDto(saved.getId(), saved.getName(), saved.getSlug(), saved.getDescription(), saved.getActive());
    }

    @Transactional(readOnly = true)
    public List<ProductDto> listProducts(String regionCode, Long categoryId, String search, boolean activeOnly) {
        Region activeRegion = resolveRegion(regionCode);
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        List<Product> products = productRepository.searchProducts(categoryId, normalizedSearch, activeOnly);

        Map<Long, List<RegionalInventory>> inventoriesByProduct = inventoryRepository.findAllWithDetails().stream()
                .collect(Collectors.groupingBy(ri -> ri.getProduct().getId()));

        return products.stream()
                .map(p -> toProductDto(p, activeRegion, inventoriesByProduct.getOrDefault(p.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDto getProduct(Long productId, String regionCode) {
        Region activeRegion = resolveRegion(regionCode);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        List<RegionalInventory> inventories = inventoryRepository.findAllByProductId(productId);
        return toProductDto(product, activeRegion, inventories);
    }

    @Transactional
    public ProductDto createProduct(Long actorId, ProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateResourceException("Product SKU already exists: " + sku);
        }
        String slug = toSlug(request.slug() != null && !request.slug().isBlank() ? request.slug() : request.name());
        if (productRepository.existsBySlugIgnoreCase(slug)) {
            slug = slug + "-" + System.currentTimeMillis();
        }
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        Product product = new Product();
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setSlug(slug);
        product.setBrand(request.brand().trim());
        product.setDescription(request.description().trim());
        product.setBasePriceUsd(request.basePriceUsd());
        product.setImageUrl(request.imageUrl());
        product.setCategory(category);
        product.setActive(request.active() == null || request.active());
        Product saved = productRepository.save(product);

        List<Region> regions = regionRepository.findAllByOrderByRegionCodeAsc();
        for (Region region : regions) {
            RegionalInventory inv = new RegionalInventory();
            inv.setProduct(saved);
            inv.setRegion(region);
            inv.setStockQuantity(15);
            inv.setReservedQuantity(0);
            inv.setReorderThreshold(5);
            inventoryRepository.save(inv);
        }

        auditLogService.log(actorId, "PRODUCT_CREATED", "PRODUCT", saved.getId(), "Created SKU " + saved.getSku());
        Region defaultRegion = regions.isEmpty() ? null : regions.get(0);
        return getProduct(saved.getId(), defaultRegion != null ? defaultRegion.getRegionCode() : "US-EAST");
    }

    @Transactional
    public ProductDto updateProduct(Long actorId, Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        String sku = request.sku().trim().toUpperCase();
        if (!product.getSku().equalsIgnoreCase(sku) && productRepository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateResourceException("Product SKU already exists: " + sku);
        }
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        product.setSku(sku);
        product.setName(request.name().trim());
        product.setBrand(request.brand().trim());
        product.setDescription(request.description().trim());
        product.setBasePriceUsd(request.basePriceUsd());
        product.setImageUrl(request.imageUrl());
        product.setCategory(category);
        product.setActive(request.active() == null || request.active());
        Product saved = productRepository.save(product);

        auditLogService.log(actorId, "PRODUCT_UPDATED", "PRODUCT", saved.getId(), "Updated SKU " + saved.getSku());
        return getProduct(saved.getId(), "US-EAST");
    }

    private Region resolveRegion(String regionCode) {
        if (regionCode != null && !regionCode.isBlank()) {
            return regionRepository.findByRegionCodeIgnoreCase(regionCode.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + regionCode));
        }
        return regionRepository.findByRegionCodeIgnoreCase("US-EAST")
                .orElseGet(() -> regionRepository.findByActiveTrueOrderByRegionCodeAsc().stream()
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException("No active regions configured")));
    }

    private ProductDto toProductDto(Product product, Region activeRegion, List<RegionalInventory> inventories) {
        RegionalInventory activeInv = inventories.stream()
                .filter(i -> i.getRegion().getId().equals(activeRegion.getId()))
                .findFirst()
                .orElse(null);

        BigDecimal displayPrice = pricingService.calculateRegionalUnitPrice(product, activeRegion, activeInv);
        boolean overridden = activeInv != null && activeInv.getLocalPriceOverride() != null;
        int available = activeInv != null ? activeInv.getAvailableQuantity() : 0;
        boolean lowStock = activeInv != null && available <= activeInv.getReorderThreshold();

        List<ProductRegionAvailabilityDto> regionBreakdowns = inventories.stream()
                .map(inv -> {
                    Region r = inv.getRegion();
                    int avail = inv.getAvailableQuantity();
                    return new ProductRegionAvailabilityDto(
                            r.getRegionCode(),
                            r.getName(),
                            r.getWarehouseCode(),
                            r.getWarehouseCity(),
                            r.getCurrencyCode(),
                            r.getCurrencySymbol(),
                            pricingService.calculateRegionalUnitPrice(product, r, inv),
                            avail,
                            avail <= inv.getReorderThreshold());
                })
                .toList();

        return new ProductDto(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getSlug(),
                product.getBrand(),
                product.getDescription(),
                product.getBasePriceUsd(),
                product.getImageUrl(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getActive(),
                activeRegion.getRegionCode(),
                activeRegion.getCurrencyCode(),
                activeRegion.getCurrencySymbol(),
                displayPrice,
                overridden,
                available,
                lowStock,
                activeRegion.getWarehouseCode(),
                activeRegion.getEstimatedDeliveryDays(),
                regionBreakdowns);
    }

    private String toSlug(String raw) {
        return raw.toLowerCase().trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
