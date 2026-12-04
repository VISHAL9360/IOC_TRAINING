package com.moviebooking.lld.factory;

import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.strategy.*;

public final class PaymentStrategyFactory {

    private PaymentStrategyFactory() {}

    public static PaymentStrategy create(PaymentMethod method) {
        return switch (method) {
            case CARD, NET_BANKING -> new CardPaymentStrategy();
            case UPI -> new UpiPaymentStrategy();
            case WALLET -> new WalletPaymentStrategy();
        };
    }
}
