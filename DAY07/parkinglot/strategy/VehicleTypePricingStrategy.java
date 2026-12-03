package strategy;

import enums.VehicleType;
import model.ParkingTicket;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Tiered hourly pricing strategy that charges different hourly rates per VehicleType
 * (defaults: BIKE Rs.20/hr, CAR Rs.50/hr, TRUCK Rs.100/hr).
 */
public class VehicleTypePricingStrategy implements PricingStrategy {
    private final Map<VehicleType, Double> hourlyRates;

    public VehicleTypePricingStrategy() {
        this.hourlyRates = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            this.hourlyRates.put(type, type.getDefaultHourlyRate());
        }
    }

    public VehicleTypePricingStrategy(Map<VehicleType, Double> customRates) {
        Objects.requireNonNull(customRates, "Custom rates map must not be null.");
        this.hourlyRates = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            Double rate = customRates.getOrDefault(type, type.getDefaultHourlyRate());
            if (rate == null || rate <= 0) {
                throw new IllegalArgumentException("Hourly rate for " + type + " must be positive.");
            }
            this.hourlyRates.put(type, rate);
        }
    }

    @Override
    public double calculateFee(ParkingTicket ticket) {
        long hours = PricingStrategy.computeBillableHours(ticket);
        double rate = hourlyRates.get(ticket.getVehicle().getVehicleType());
        return hours * rate;
    }
}
