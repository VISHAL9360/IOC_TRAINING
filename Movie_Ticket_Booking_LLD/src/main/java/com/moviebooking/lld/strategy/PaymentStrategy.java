package com.moviebooking.lld.strategy;

import com.moviebooking.lld.model.Payment;

public interface PaymentStrategy {
    Payment processPayment(double amount);
}
