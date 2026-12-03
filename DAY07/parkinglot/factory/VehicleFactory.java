package factory;

import enums.VehicleType;
import model.Bike;
import model.Car;
import model.Truck;
import model.Vehicle;

import java.util.Objects;

/**
 * Factory pattern implementation that encapsulates concrete Vehicle instantiation.
 */
public class VehicleFactory {
    private VehicleFactory() {}

    public static Vehicle create(VehicleType type, String licensePlate) {
        return create(type, licensePlate, null);
    }

    public static Vehicle create(VehicleType type, String licensePlate, String color) {
        Objects.requireNonNull(type, "Vehicle type must not be null.");
        return switch (type) {
            case BIKE  -> new Bike(licensePlate, color);
            case CAR   -> new Car(licensePlate, color);
            case TRUCK -> new Truck(licensePlate, color);
        };
    }
}
