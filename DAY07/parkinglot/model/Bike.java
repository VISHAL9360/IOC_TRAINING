package model;

import enums.VehicleType;

/**
 * Two-wheeler vehicle entity.
 */
public class Bike extends Vehicle {
    public Bike(String licensePlate) {
        super(licensePlate, VehicleType.BIKE);
    }

    public Bike(String licensePlate, String color) {
        super(licensePlate, VehicleType.BIKE, color);
    }
}
