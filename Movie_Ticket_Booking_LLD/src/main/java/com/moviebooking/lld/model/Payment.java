package com.moviebooking.lld.model;

import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.enums.PaymentStatus;
import java.time.LocalDateTime;

public class Payment {
    private final String paymentId;
    private final double amount;
    private final PaymentMethod method;
    private PaymentStatus status;
    private final String transactionRef;
    private final LocalDateTime timestamp;

    public Payment(String paymentId, double amount, PaymentMethod method, PaymentStatus status, String transactionRef) {
        this.paymentId = paymentId;
        this.amount = amount;
        this.method = method;
        this.status = status;
        this.transactionRef = transactionRef;
        this.timestamp = LocalDateTime.now();
    }

    public void markRefunded() {
        if (this.status == PaymentStatus.SUCCESS) {
            this.status = PaymentStatus.REFUNDED;
        }
    }

    public String getPaymentId() { return paymentId; }
    public double getAmount() { return amount; }
    public PaymentMethod getMethod() { return method; }
    public PaymentStatus getStatus() { return status; }
    public String getTransactionRef() { return transactionRef; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
