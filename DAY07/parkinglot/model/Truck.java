package model;

import enums.VehicleType;

/**
 * Heavy commercial truck entity.
 */
public class Truck extends Vehicle {
    public Truck(String licensePlate) {
        super(licensePlate, VehicleType.TRUCK);
    }

    public Truck(String licensePlate, String color) {
        super(licensePlate, VehicleType.TRUCK, color);
    }
}
