package strategy;

import model.ParkingTicket;

/**
 * Flat hourly pricing strategy applied uniformly regardless of vehicle type.
 */
public class HourlyPricingStrategy implements PricingStrategy {
    private final double ratePerHour;

    public HourlyPricingStrategy(double ratePerHour) {
        if (ratePerHour <= 0) {
            throw new IllegalArgumentException("Hourly rate must be positive.");
        }
        this.ratePerHour = ratePerHour;
    }

    @Override
    public double calculateFee(ParkingTicket ticket) {
        return PricingStrategy.computeBillableHours(ticket) * ratePerHour;
    }
}
