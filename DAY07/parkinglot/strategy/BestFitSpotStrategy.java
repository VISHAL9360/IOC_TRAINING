package strategy;

import model.ParkingFloor;
import model.ParkingSpot;
import model.Vehicle;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Selects the tightest-fitting available spot (smallest SpotType capacity rank that
 * accommodates the vehicle) across all floors, preserving larger spots for larger vehicles.
 */
public class BestFitSpotStrategy implements ParkingStrategy {

    @Override
    public Optional<ParkingSpot> findSpot(List<ParkingFloor> floors, Vehicle vehicle) {
        Objects.requireNonNull(floors, "Floors list must not be null.");
        Objects.requireNonNull(vehicle, "Vehicle must not be null.");

        return floors.stream()
                .flatMap(floor -> floor.getSpots().stream())
                .filter(spot -> spot.isAvailable() && spot.canFit(vehicle.getVehicleType()))
                .min(Comparator.comparingInt(spot -> spot.getSpotType().getCapacityRank()));
    }
}
