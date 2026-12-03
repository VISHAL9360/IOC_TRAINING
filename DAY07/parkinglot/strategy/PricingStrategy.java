package strategy;

import model.ParkingTicket;

import java.time.Duration;
import java.util.Objects;

/**
 * Strategy interface for calculating parking fees from a closed ticket.
 */
public interface PricingStrategy {
    double calculateFee(ParkingTicket ticket);

    /**
     * Validates that the ticket is closed and returns billable hours rounded up (minimum 1 hour).
     */
    static long computeBillableHours(ParkingTicket ticket) {
        Objects.requireNonNull(ticket, "Parking ticket must not be null.");
        if (ticket.getExitTime() == null) {
            throw new IllegalStateException("Ticket has not been closed yet.");
        }
        long minutes = Duration.between(ticket.getEntryTime(), ticket.getExitTime()).toMinutes();
        return Math.max(1L, (long) Math.ceil(minutes / 60.0));
    }
}
