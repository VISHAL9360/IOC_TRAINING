package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.entity.Product;
import com.multiregion.ecommerce.entity.Region;
import com.multiregion.ecommerce.entity.RegionalInventory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PricingService {

    public BigDecimal calculateRegionalUnitPrice(Product product, Region region, RegionalInventory inventory) {
        if (inventory != null && inventory.getLocalPriceOverride() != null) {
            return scaleMoney(inventory.getLocalPriceOverride(), region.getCurrencyCode());
        }
        BigDecimal converted = product.getBasePriceUsd().multiply(region.getExchangeRateFromUsd());
        return scaleMoney(converted, region.getCurrencyCode());
    }

    public BigDecimal calculateTax(BigDecimal subtotal, BigDecimal taxRatePercent, String currencyCode) {
        BigDecimal tax = subtotal.multiply(taxRatePercent).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        return scaleMoney(tax, currencyCode);
    }

    public BigDecimal convertToUsd(BigDecimal localAmount, BigDecimal exchangeRateFromUsd) {
        if (exchangeRateFromUsd == null || exchangeRateFromUsd.compareTo(BigDecimal.ZERO) <= 0) {
            return localAmount.setScale(2, RoundingMode.HALF_UP);
        }
        return localAmount.divide(exchangeRateFromUsd, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal scaleMoney(BigDecimal amount, String currencyCode) {
        int scale = "JPY".equalsIgnoreCase(currencyCode) ? 0 : 2;
        return amount.setScale(scale, RoundingMode.HALF_UP);
    }
}
