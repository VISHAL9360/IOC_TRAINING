package com.moviebooking.lld.strategy;

import com.moviebooking.lld.model.Show;
import com.moviebooking.lld.model.ShowSeat;

public class StandardPricingStrategy implements PricingStrategy {

    @Override
    public double calculateSeatPrice(Show show, ShowSeat showSeat) {
        double raw = show.getBasePrice() * showSeat.getSeat().getSeatType().getPriceMultiplier();
        return Math.round(raw * 100.0) / 100.0;
    }
}
