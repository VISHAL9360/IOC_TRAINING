package com.multiregion.ecommerce;

import com.multiregion.ecommerce.entity.Product;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.entity.RegionalInventory;
import com.multiregion.ecommerce.service.PricingService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricingServiceTest {

    private final PricingService pricingService = new PricingService();

    @Test
    void calculatesConvertedAndOverriddenRegionalPrices() {
        Product product = new Product();
        product.setBasePriceUsd(new BigDecimal("100.00"));

        Region eu = new Region();
        eu.setCurrencyCode("EUR");
        eu.setExchangeRateFromUsd(new BigDecimal("0.9200"));

        assertEquals(new BigDecimal("92.00"), pricingService.calculateRegionalUnitPrice(product, eu, null));

        RegionalInventory overrideInv = new RegionalInventory();
        overrideInv.setLocalPriceOverride(new BigDecimal("85.50"));
        assertEquals(new BigDecimal("85.50"), pricingService.calculateRegionalUnitPrice(product, eu, overrideInv));
    }

    @Test
    void roundsZeroDecimalsForJpyAndCalculatesTaxAndUsdConversion() {
        Product product = new Product();
        product.setBasePriceUsd(new BigDecimal("75.00"));

        Region jp = new Region();
        jp.setCurrencyCode("JPY");
        jp.setExchangeRateFromUsd(new BigDecimal("152.0000"));
        jp.setTaxRatePercent(new BigDecimal("10.00"));

        BigDecimal unit = pricingService.calculateRegionalUnitPrice(product, jp, null);
        assertEquals(new BigDecimal("11400"), unit);

        BigDecimal tax = pricingService.calculateTax(unit, jp.getTaxRatePercent(), "JPY");
        assertEquals(new BigDecimal("1140"), tax);

        BigDecimal usd = pricingService.convertToUsd(new BigDecimal("15200"), jp.getExchangeRateFromUsd());
        assertEquals(new BigDecimal("100.00"), usd);
    }
}
