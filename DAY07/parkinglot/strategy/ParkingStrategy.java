package strategy;

import model.ParkingFloor;
import model.ParkingSpot;
import model.Vehicle;

import java.util.List;
import java.util.Optional;

/**
 * Strategy interface for selecting an available parking spot for an incoming vehicle.
 */
public interface ParkingStrategy {
    Optional<ParkingSpot> findSpot(List<ParkingFloor> floors, Vehicle vehicle);
}
