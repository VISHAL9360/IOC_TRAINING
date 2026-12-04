package com.moviebooking.lld.strategy;

import com.moviebooking.lld.model.Show;
import com.moviebooking.lld.model.ShowSeat;

public interface PricingStrategy {
    double calculateSeatPrice(Show show, ShowSeat showSeat);
}
