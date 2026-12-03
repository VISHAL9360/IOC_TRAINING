package strategy;

import model.ParkingFloor;
import model.ParkingSpot;
import model.Vehicle;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Allocates the first available compatible spot encountered across floors in ascending order.
 */
public class FirstAvailableSpotStrategy implements ParkingStrategy {

    @Override
    public Optional<ParkingSpot> findSpot(List<ParkingFloor> floors, Vehicle vehicle) {
        Objects.requireNonNull(floors, "Floors list must not be null.");
        Objects.requireNonNull(vehicle, "Vehicle must not be null.");

        for (ParkingFloor floor : floors) {
            for (ParkingSpot spot : floor.getSpots()) {
                if (spot.isAvailable() && spot.canFit(vehicle.getVehicleType())) {
                    return Optional.of(spot);
                }
            }
        }
        return Optional.empty();
    }
}
