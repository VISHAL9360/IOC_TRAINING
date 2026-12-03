package model;

import enums.VehicleType;

import java.util.Locale;
import java.util.Objects;

/**
 * Abstract base domain entity representing a vehicle entering the parking lot.
 */
public abstract class Vehicle {
    private final String licensePlate;
    private final VehicleType vehicleType;
    private final String color;

    public Vehicle(String licensePlate, VehicleType vehicleType) {
        this(licensePlate, vehicleType, "Unspecified");
    }

    public Vehicle(String licensePlate, VehicleType vehicleType, String color) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new IllegalArgumentException("License plate must not be blank.");
        }
        this.licensePlate = normalizePlate(licensePlate);
        this.vehicleType = Objects.requireNonNull(vehicleType, "Vehicle type must not be null.");
        this.color = (color == null || color.isBlank()) ? "Unspecified" : color.trim();
    }

    /**
     * Normalizes a license plate string so lookups and duplicate checks are case- and whitespace-insensitive.
     */
    public static String normalizePlate(String licensePlate) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new IllegalArgumentException("License plate must not be blank.");
        }
        return licensePlate.trim().toUpperCase(Locale.ROOT);
    }

    public String getLicensePlate()     { return licensePlate; }
    public VehicleType getVehicleType() { return vehicleType; }
    public String getColor()            { return color; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle other)) return false;
        return licensePlate.equals(other.licensePlate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(licensePlate);
    }

    @Override
    public String toString() {
        return vehicleType + " [" + licensePlate + ", " + color + "]";
    }
}
