package com.moviebooking.lld.strategy;

import com.moviebooking.lld.model.Show;
import com.moviebooking.lld.model.ShowSeat;
import java.time.DayOfWeek;

/**
 * Applies weekend/evening show multiplier and high-occupancy surge pricing (>70% filled).
 */
public class DynamicSurgePricingStrategy implements PricingStrategy {

    @Override
    public double calculateSeatPrice(Show show, ShowSeat showSeat) {
        double price = show.getBasePrice() * showSeat.getSeat().getSeatType().getPriceMultiplier();

        DayOfWeek day = show.getStartTime().getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            price *= 1.15;
        }
        if (show.getStartTime().getHour() >= 18) {
            price *= 1.10;
        }
        if (show.getOccupancyRatio() >= 0.70) {
            price *= 1.20;
        }

        return Math.round(price * 100.0) / 100.0;
    }
}
