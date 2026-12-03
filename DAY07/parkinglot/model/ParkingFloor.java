package model;

import enums.SpotStatus;
import enums.SpotType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents a single floor in the parking facility containing typed parking spots.
 */
public class ParkingFloor {
    private final int floorNumber;
    private final List<ParkingSpot> spots;

    public ParkingFloor(int floorNumber) {
        if (floorNumber < 0) {
            throw new IllegalArgumentException("Floor number must be non-negative.");
        }
        this.floorNumber = floorNumber;
        this.spots = new ArrayList<>();
    }

    public void addSpot(ParkingSpot spot) {
        Objects.requireNonNull(spot, "Spot must not be null.");
        boolean duplicate = spots.stream().anyMatch(s -> s.getSpotId().equalsIgnoreCase(spot.getSpotId()));
        if (duplicate) {
            throw new IllegalArgumentException(
                    "Duplicate spot ID " + spot.getSpotId() + " on floor " + floorNumber + ".");
        }
        spots.add(spot);
    }

    public List<ParkingSpot> getSpots() {
        return Collections.unmodifiableList(spots);
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public long countAvailable(SpotType type) {
        return spots.stream()
                .filter(s -> s.getSpotType() == type && s.isAvailable())
                .count();
    }

    public long countTotal(SpotType type) {
        return spots.stream()
                .filter(s -> s.getSpotType() == type)
                .count();
    }

    public long getTotalAvailableSpots() {
        return spots.stream().filter(ParkingSpot::isAvailable).count();
    }

    public int getTotalSpots() {
        return spots.size();
    }

    public void displayStatus() {
        System.out.printf("  Floor %d (Available: %d/%d | BIKE: %d/%d, COMPACT: %d/%d, LARGE: %d/%d):%n",
                floorNumber,
                getTotalAvailableSpots(), getTotalSpots(),
                countAvailable(SpotType.BIKE_SPOT), countTotal(SpotType.BIKE_SPOT),
                countAvailable(SpotType.COMPACT_SPOT), countTotal(SpotType.COMPACT_SPOT),
                countAvailable(SpotType.LARGE_SPOT), countTotal(SpotType.LARGE_SPOT));

        for (ParkingSpot spot : spots) {
            SpotStatus status = spot.getStatus();
            String label = switch (status) {
                case AVAILABLE   -> "FREE ";
                case OCCUPIED    -> "BUSY ";
                case MAINTENANCE -> "MAINT";
            };
            String vehicle = status == SpotStatus.OCCUPIED && spot.getParkedVehicle() != null
                    ? " -> " + spot.getParkedVehicle()
                    : "";
            System.out.printf("    [%s] %-8s %-13s%s%n", label, spot.getSpotId(), spot.getSpotType(), vehicle);
        }
    }
}
