import enums.PaymentMethod;
import enums.SpotType;
import enums.VehicleType;
import factory.VehicleFactory;
import model.ParkingFloor;
import model.ParkingSpot;
import model.Vehicle;
import service.ParkingLot;
import service.ParkingService;
import service.PaymentService;
import strategy.BestFitSpotStrategy;
import strategy.FirstAvailableSpotStrategy;
import strategy.VehicleTypePricingStrategy;

import java.time.LocalDateTime;

public class Main {

    public static void main(String[] args) {

        // ── Bootstrap (Thread-Safe Singleton) ─────────────────────
        ParkingLot lot = ParkingLot.getInstance("City Center Parking");

        // ── Add Floors ────────────────────────────────────────────
        lot.addFloor(new ParkingFloor(1));
        lot.addFloor(new ParkingFloor(2));

        // ── Add Spots – Floor 1 ───────────────────────────────────
        lot.addSpot(1, new ParkingSpot("B101", SpotType.BIKE_SPOT));
        lot.addSpot(1, new ParkingSpot("B102", SpotType.BIKE_SPOT));
        lot.addSpot(1, new ParkingSpot("C101", SpotType.COMPACT_SPOT));
        lot.addSpot(1, new ParkingSpot("C102", SpotType.COMPACT_SPOT));
        lot.addSpot(1, new ParkingSpot("L101", SpotType.LARGE_SPOT));

        // ── Add Spots – Floor 2 ───────────────────────────────────
        lot.addSpot(2, new ParkingSpot("B201", SpotType.BIKE_SPOT));
        lot.addSpot(2, new ParkingSpot("C201", SpotType.COMPACT_SPOT));
        lot.addSpot(2, new ParkingSpot("L201", SpotType.LARGE_SPOT));
        lot.addSpot(2, new ParkingSpot("L202", SpotType.LARGE_SPOT));

        // ── Services (Best-Fit Allocation + Vehicle-Type Pricing) ─
        ParkingService parkingService = new ParkingService(lot, new BestFitSpotStrategy());
        PaymentService paymentService = new PaymentService(new VehicleTypePricingStrategy());

        // ── Spot Maintenance Toggle ───────────────────────────────
        lot.findSpotById("B201").ifPresent(ParkingSpot::markUnderMaintenance);

        // ── Create Vehicles via Factory ───────────────────────────
        Vehicle bike1  = VehicleFactory.create(VehicleType.BIKE,  "TN38AB1111", "Black");
        Vehicle car1   = VehicleFactory.create(VehicleType.CAR,   "TN38AB2222", "White");
        Vehicle car2   = VehicleFactory.create(VehicleType.CAR,   "TN38AB3333", "Silver");
        Vehicle truck1 = VehicleFactory.create(VehicleType.TRUCK, "TN38AB4444", "Blue");
        Vehicle bike2  = VehicleFactory.create(VehicleType.BIKE,  "TN38AB5555", "Red");

        // ── Park Vehicles (simulate car1 entered 3 hours ago) ─────
        parkingService.parkVehicle(bike1);
        parkingService.parkVehicle(car1, LocalDateTime.now().minusHours(3));
        parkingService.parkVehicle(car2);
        parkingService.parkVehicle(truck1);
        parkingService.parkVehicle(bike2);

        // ── Display Status ────────────────────────────────────────
        parkingService.displayAvailableSpots();
        parkingService.displayParkingStatus();

        // ── Lookup Parked Vehicle ─────────────────────────────────
        System.out.println("\n===== VEHICLE LOOKUP =====");
        parkingService.findParkedVehicle("tn38ab2222")
                .ifPresent(t -> System.out.println("Located: " + t));

        // ── Duplicate Park Attempt ────────────────────────────────
        System.out.println("\n===== DUPLICATE PARK ATTEMPT =====");
        try {
            parkingService.parkVehicle(car1);
        } catch (IllegalStateException e) {
            System.out.println("ERROR: " + e.getMessage());
        }

        // ── Payment Failure & Ticket Recovery Scenario ────────────
        System.out.println("\n===== PAYMENT FAILURE RECOVERY =====");
        paymentService.setSimulateNextFailure(true);
        try {
            parkingService.unparkVehicle("TN38AB2222", paymentService, PaymentMethod.CARD);
        } catch (IllegalStateException e) {
            System.out.println("ERROR: " + e.getMessage());
        }

        // Retry payment for car1 (3 hours @ Rs.50/hr = Rs.150) & unpark truck1 (Rs.100)
        parkingService.unparkVehicle("TN38AB2222", paymentService, PaymentMethod.UPI);
        parkingService.unparkVehicle("TN38AB4444", paymentService, PaymentMethod.CARD);

        // Clear maintenance on B201 and swap strategy dynamically
        lot.findSpotById("B201").ifPresent(ParkingSpot::clearMaintenance);
        parkingService.setParkingStrategy(new FirstAvailableSpotStrategy());

        // ── Status After Exit ─────────────────────────────────────
        parkingService.displayParkingStatus();

        // ── Parking Full Scenario ─────────────────────────────────
        // Fill all 3 remaining large spots (L101, L201, L202) before attempting truck5
        Vehicle truck2 = VehicleFactory.create(VehicleType.TRUCK, "TN38AB6666", "Yellow");
        Vehicle truck3 = VehicleFactory.create(VehicleType.TRUCK, "TN38AB7777", "Grey");
        Vehicle truck4 = VehicleFactory.create(VehicleType.TRUCK, "TN38AB8888", "Green");
        Vehicle truck5 = VehicleFactory.create(VehicleType.TRUCK, "TN38AB8899", "White");
        parkingService.parkVehicle(truck2);
        parkingService.parkVehicle(truck3);
        parkingService.parkVehicle(truck4);

        System.out.println("\n===== PARKING FULL SCENARIO =====");
        try {
            parkingService.parkVehicle(truck5);
        } catch (IllegalStateException e) {
            System.out.println("ERROR: " + e.getMessage());
        }

        // ── Invalid Ticket Scenario ───────────────────────────────
        System.out.println("\n===== INVALID TICKET SCENARIO =====");
        try {
            parkingService.unparkVehicle("TN38AB9999", paymentService, PaymentMethod.CASH);
        } catch (IllegalArgumentException e) {
            System.out.println("ERROR: " + e.getMessage());
        }

        // ── Final Lot Summary ─────────────────────────────────────
        parkingService.displayLotSummary();
    }
}
