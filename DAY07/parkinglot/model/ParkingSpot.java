package model;

import enums.SpotStatus;
import enums.SpotType;
import enums.VehicleType;

import java.util.Objects;

/**
 * Represents an individual physical parking spot with thread-safe occupancy transitions.
 */
public class ParkingSpot {
    private final String spotId;
    private final SpotType spotType;
    private SpotStatus status;
    private Vehicle parkedVehicle;

    public ParkingSpot(String spotId, SpotType spotType) {
        if (spotId == null || spotId.isBlank()) {
            throw new IllegalArgumentException("Spot ID must not be blank.");
        }
        this.spotId = spotId.trim();
        this.spotType = Objects.requireNonNull(spotType, "Spot type must not be null.");
        this.status = SpotStatus.AVAILABLE;
    }

    public boolean canFit(VehicleType vehicleType) {
        return spotType.canAccommodate(vehicleType);
    }

    public synchronized boolean isAvailable() {
        return status == SpotStatus.AVAILABLE;
    }

    public synchronized void park(Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null.");
        if (!isAvailable()) {
            throw new IllegalStateException("Spot " + spotId + " is currently " + status + ".");
        }
        if (!canFit(vehicle.getVehicleType())) {
            throw new IllegalArgumentException(
                    "Vehicle type " + vehicle.getVehicleType() + " does not fit in " + spotType + " (" + spotId + ").");
        }
        this.parkedVehicle = vehicle;
        this.status = SpotStatus.OCCUPIED;
    }

    public synchronized void release() {
        this.parkedVehicle = null;
        this.status = SpotStatus.AVAILABLE;
    }

    public synchronized void markUnderMaintenance() {
        if (status == SpotStatus.OCCUPIED) {
            throw new IllegalStateException("Cannot place occupied spot " + spotId + " under maintenance.");
        }
        this.status = SpotStatus.MAINTENANCE;
    }

    public synchronized void clearMaintenance() {
        if (status == SpotStatus.MAINTENANCE) {
            this.status = SpotStatus.AVAILABLE;
        }
    }

    public String getSpotId()                      { return spotId; }
    public SpotType getSpotType()                  { return spotType; }
    public synchronized SpotStatus getStatus()     { return status; }
    public synchronized Vehicle getParkedVehicle() { return parkedVehicle; }
}
