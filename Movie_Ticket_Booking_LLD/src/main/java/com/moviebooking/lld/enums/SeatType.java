package com.moviebooking.lld.enums;

public enum SeatType {
    REGULAR(1.0),
    PREMIUM(1.4),
    VIP(1.8),
    RECLINER(2.2);

    private final double priceMultiplier;

    SeatType(double priceMultiplier) {
        this.priceMultiplier = priceMultiplier;
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }
}
