package model;

import enums.PaymentMethod;
import enums.PaymentStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

/**
 * Payment transaction record linked to a parking ticket.
 */
public class Payment {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String paymentId;
    private final String ticketId;
    private final double amount;
    private final PaymentMethod paymentMethod;
    private PaymentStatus status;
    private LocalDateTime paymentTime;
    private String failureReason;

    public Payment(String ticketId, double amount) {
        this(ticketId, amount, PaymentMethod.CASH);
    }

    public Payment(String ticketId, double amount, PaymentMethod paymentMethod) {
        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException("Ticket ID must not be blank.");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("Payment amount must be non-negative.");
        }
        this.paymentId     = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.ticketId      = ticketId;
        this.amount        = amount;
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "Payment method must not be null.");
        this.status        = PaymentStatus.PENDING;
    }

    public void markSuccess() {
        this.status = PaymentStatus.SUCCESS;
        this.paymentTime = LocalDateTime.now();
        this.failureReason = null;
    }

    public void markFailed() {
        markFailed("Payment declined");
    }

    public void markFailed(String reason) {
        this.status = PaymentStatus.FAILED;
        this.paymentTime = LocalDateTime.now();
        this.failureReason = (reason == null || reason.isBlank()) ? "Payment declined" : reason.trim();
    }

    public String getFormattedPaymentTime() {
        return paymentTime != null ? paymentTime.format(TIME_FORMATTER) : "PENDING";
    }

    public String getPaymentId()            { return paymentId; }
    public String getTicketId()             { return ticketId; }
    public double getAmount()               { return amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public PaymentStatus getStatus()        { return status; }
    public LocalDateTime getPaymentTime()   { return paymentTime; }
    public String getFailureReason()        { return failureReason; }

    @Override
    public String toString() {
        return String.format("Payment[%s | Ticket: %s | Rs.%.2f via %s | %s]",
                paymentId, ticketId, amount, paymentMethod, status);
    }
}
