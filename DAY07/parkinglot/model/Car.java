package model;

import enums.VehicleType;

/**
 * Compact passenger car entity.
 */
public class Car extends Vehicle {
    public Car(String licensePlate) {
        super(licensePlate, VehicleType.CAR);
    }

    public Car(String licensePlate, String color) {
        super(licensePlate, VehicleType.CAR, color);
    }
}
