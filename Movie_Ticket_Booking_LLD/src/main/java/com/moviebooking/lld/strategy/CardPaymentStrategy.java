package com.moviebooking.lld.strategy;

import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.enums.PaymentStatus;
import com.moviebooking.lld.model.Payment;
import java.util.UUID;

public class CardPaymentStrategy implements PaymentStrategy {
    private final boolean shouldSucceed;

    public CardPaymentStrategy() {
        this(true);
    }

    public CardPaymentStrategy(boolean shouldSucceed) {
        this.shouldSucceed = shouldSucceed;
    }

    @Override
    public Payment processPayment(double amount) {
        String id = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String ref = "CARD-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        PaymentStatus status = shouldSucceed ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
        return new Payment(id, amount, PaymentMethod.CARD, status, ref);
    }
}
