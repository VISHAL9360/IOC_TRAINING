package com.moviebooking.lld.strategy;

import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.enums.PaymentStatus;
import com.moviebooking.lld.model.Payment;
import java.util.UUID;

public class WalletPaymentStrategy implements PaymentStrategy {
    @Override
    public Payment processPayment(double amount) {
        String id = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String ref = "WAL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return new Payment(id, amount, PaymentMethod.WALLET, PaymentStatus.SUCCESS, ref);
    }
}
