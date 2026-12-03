package service;

import enums.PaymentMethod;
import enums.PaymentStatus;
import model.ParkingTicket;
import model.Payment;
import strategy.PricingStrategy;

import java.util.Objects;

/**
 * Handles parking fee calculation via PricingStrategy and exit payment processing.
 */
public class PaymentService {

    private PricingStrategy pricingStrategy;
    private boolean simulateNextFailure;

    public PaymentService(PricingStrategy pricingStrategy) {
        this.pricingStrategy = Objects.requireNonNull(pricingStrategy, "Pricing strategy must not be null.");
        this.simulateNextFailure = false;
    }

    public void setPricingStrategy(PricingStrategy pricingStrategy) {
        this.pricingStrategy = Objects.requireNonNull(pricingStrategy, "Pricing strategy must not be null.");
    }

    /**
     * Enables simulating a single payment gateway failure on the next transaction.
     */
    public void setSimulateNextFailure(boolean simulateNextFailure) {
        this.simulateNextFailure = simulateNextFailure;
    }

    public double calculateFee(ParkingTicket ticket) {
        return pricingStrategy.calculateFee(ticket);
    }

    public boolean processPayment(ParkingTicket ticket, double amount) {
        Payment payment = processPaymentDetails(ticket, amount, PaymentMethod.CASH);
        return payment.getStatus() == PaymentStatus.SUCCESS;
    }

    public Payment processPaymentDetails(ParkingTicket ticket, double amount, PaymentMethod method) {
        Objects.requireNonNull(ticket, "Parking ticket must not be null.");
        Objects.requireNonNull(method, "Payment method must not be null.");

        Payment payment = new Payment(ticket.getTicketId(), amount, method);
        if (simulateNextFailure) {
            simulateNextFailure = false;
            payment.markFailed("Simulated gateway timeout");
            return payment;
        }

        payment.markSuccess();
        return payment;
    }
}
