package com.multiregion.ecommerce;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.multiregion.ecommerce.entity.*;
import com.multiregion.ecommerce.enums.AccountStatus;
import com.multiregion.ecommerce.enums.Role;
import com.multiregion.ecommerce.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MultiRegionOrderLifecycleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private UserRepository userRepository;
    @Autowired private RegionRepository regionRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private RegionalInventoryRepository inventoryRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    private Region regionIn;
    private Region regionUs;
    private Product product;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        orderRepository.deleteAll();
        cartItemRepository.deleteAll();
        inventoryRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        regionRepository.deleteAll();
        userRepository.deleteAll();

        regionUs = new Region();
        regionUs.setRegionCode("US-EAST");
        regionUs.setName("North America");
        regionUs.setCurrencyCode("USD");
        regionUs.setCurrencySymbol("$");
        regionUs.setExchangeRateFromUsd(new BigDecimal("1.0000"));
        regionUs.setTaxRatePercent(new BigDecimal("8.25"));
        regionUs.setShippingBaseFee(new BigDecimal("10.00"));
        regionUs.setEstimatedDeliveryDays(2);
        regionUs.setWarehouseCode("WH-US-IAD");
        regionUs.setWarehouseCity("Ashburn, VA");
        regionUs = regionRepository.save(regionUs);

        regionIn = new Region();
        regionIn.setRegionCode("AP-SOUTH");
        regionIn.setName("India");
        regionIn.setCurrencyCode("INR");
        regionIn.setCurrencySymbol("₹");
        regionIn.setExchangeRateFromUsd(new BigDecimal("80.0000"));
        regionIn.setTaxRatePercent(new BigDecimal("18.00"));
        regionIn.setShippingBaseFee(new BigDecimal("100.00"));
        regionIn.setEstimatedDeliveryDays(2);
        regionIn.setWarehouseCode("WH-AP-BOM");
        regionIn.setWarehouseCity("Mumbai");
        regionIn = regionRepository.save(regionIn);

        Category cat = new Category();
        cat.setName("Electronics");
        cat.setSlug("electronics");
        cat = categoryRepository.save(cat);

        product = new Product();
        product.setSku("TEST-SKU-1");
        product.setName("Noise Cancelling Headset");
        product.setSlug("noise-cancelling-headset");
        product.setBrand("SoundCore");
        product.setDescription("Wireless ANC headset");
        product.setBasePriceUsd(new BigDecimal("100.00"));
        product.setCategory(cat);
        product = productRepository.save(product);

        RegionalInventory invUs = new RegionalInventory();
        invUs.setProduct(product);
        invUs.setRegion(regionUs);
        invUs.setStockQuantity(15);
        invUs.setReorderThreshold(5);
        inventoryRepository.save(invUs);

        RegionalInventory invIn = new RegionalInventory();
        invIn.setProduct(product);
        invIn.setRegion(regionIn);
        invIn.setStockQuantity(10);
        invIn.setReorderThreshold(3);
        invIn.setLocalPriceOverride(new BigDecimal("7500.00"));
        inventoryRepository.save(invIn);

        User admin = new User();
        admin.setFullName("Admin User");
        admin.setEmail("admin@test.local");
        admin.setPassword(passwordEncoder.encode("Password@123"));
        admin.setRole(Role.ADMIN);
        admin.setPreferredRegionCode("US-EAST");
        admin.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(admin);

        User customer = new User();
        customer.setFullName("Customer User");
        customer.setEmail("customer@test.local");
        customer.setPassword(passwordEncoder.encode("Password@123"));
        customer.setRole(Role.CUSTOMER);
        customer.setPreferredRegionCode("AP-SOUTH");
        customer.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(customer);
    }

    @Test
    void customerCatalogAndMultiRegionCheckoutAndCancelRestoresInventory() throws Exception {
        // Public catalog returns INR override price for AP-SOUTH
        mockMvc.perform(get("/api/products").param("regionCode", "AP-SOUTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currencyCode").value("INR"))
                .andExpect(jsonPath("$[0].displayPrice").value(7500.00))
                .andExpect(jsonPath("$[0].regionalAvailableStock").value(10));

        String customerToken = loginAndGetToken("customer@test.local", "Password@123");
        String adminToken = loginAndGetToken("admin@test.local", "Password@123");

        // Customer blocked from admin analytics
        mockMvc.perform(get("/api/analytics/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Add 2 items to AP-SOUTH cart
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": %d, "regionCode": "AP-SOUTH", "quantity": 2}
                                """.formatted(product.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotalAmount").value(15000.00))
                .andExpect(jsonPath("$.taxAmount").value(2700.00))
                .andExpect(jsonPath("$.shippingAmount").value(100.00))
                .andExpect(jsonPath("$.totalAmount").value(17800.00));

        // Checkout creates order and deducts AP-SOUTH stock from 10 to 8
        MvcResult checkoutResult = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "regionCode": "AP-SOUTH",
                                  "paymentMethod": "UPI",
                                  "shippingName": "Rohan",
                                  "shippingAddress": "12 MG Road",
                                  "shippingCity": "Bengaluru",
                                  "shippingPostalCode": "560001",
                                  "shippingPhone": "+919845011111"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.regionCode").value("AP-SOUTH"))
                .andExpect(jsonPath("$.totalAmount").value(17800.00))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        Long orderId = objectMapper.readTree(checkoutResult.getResponse().getContentAsString()).get("id").asLong();

        RegionalInventory afterOrder = inventoryRepository.findByProductIdAndRegionId(product.getId(), regionIn.getId()).orElseThrow();
        assertEquals(8, afterOrder.getStockQuantity());

        // Admin confirms order
        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newStatus": "CONFIRMED", "remarks": "Payment settled"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Customer cancels confirmed order -> stock restored back to 10
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));

        RegionalInventory afterCancel = inventoryRepository.findByProductIdAndRegionId(product.getId(), regionIn.getId()).orElseThrow();
        assertEquals(10, afterCancel.getStockQuantity());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("accessToken").asText();
    }
}
