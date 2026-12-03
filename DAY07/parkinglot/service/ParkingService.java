package service;

import enums.PaymentMethod;
import enums.PaymentStatus;
import model.ParkingFloor;
import model.ParkingSpot;
import model.ParkingTicket;
import model.Payment;
import model.Vehicle;
import strategy.ParkingStrategy;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Application service orchestrating vehicle entry, spot allocation, exit billing, and status views.
 */
public class ParkingService {

    private final ParkingLot parkingLot;
    private ParkingStrategy parkingStrategy;

    public ParkingService(ParkingLot parkingLot, ParkingStrategy parkingStrategy) {
        this.parkingLot      = Objects.requireNonNull(parkingLot, "Parking lot must not be null.");
        this.parkingStrategy = Objects.requireNonNull(parkingStrategy, "Parking strategy must not be null.");
    }

    public void setParkingStrategy(ParkingStrategy parkingStrategy) {
        this.parkingStrategy = Objects.requireNonNull(parkingStrategy, "Parking strategy must not be null.");
    }

    public ParkingTicket parkVehicle(Vehicle vehicle) {
        return parkVehicle(vehicle, LocalDateTime.now());
    }

    public ParkingTicket parkVehicle(Vehicle vehicle, LocalDateTime entryTime) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null.");
        Objects.requireNonNull(entryTime, "Entry time must not be null.");

        ParkingTicket ticket;
        synchronized (parkingLot) {
            if (parkingLot.hasActiveTicket(vehicle.getLicensePlate())) {
                throw new IllegalStateException("Vehicle " + vehicle.getLicensePlate() + " is already parked.");
            }

            ParkingSpot spot = parkingLot.findAvailableSpot(vehicle, parkingStrategy)
                    .orElseThrow(() -> new IllegalStateException(
                            "Parking full! No available spot for " + vehicle.getVehicleType()));

            ticket = parkingLot.generateTicket(vehicle, spot, entryTime);
        }

        System.out.println("\n===== ENTRY TICKET =====");
        System.out.println("Lot          : " + parkingLot.getName());
        System.out.println("Ticket ID    : " + ticket.getTicketId());
        System.out.println("Vehicle      : " + vehicle.getLicensePlate() + " (" + vehicle.getVehicleType() + ", " + vehicle.getColor() + ")");
        System.out.println("Parking Floor: " + ticket.getFloorNumber());
        System.out.println("Parking Spot : " + ticket.getSpot().getSpotId() + " [" + ticket.getSpot().getSpotType() + "]");
        System.out.println("Entry Time   : " + ticket.getFormattedEntryTime());
        System.out.println("Status       : PARKED");

        return ticket;
    }

    public void unparkVehicle(String licensePlate, PaymentService paymentService) {
        unparkVehicle(licensePlate, paymentService, PaymentMethod.UPI);
    }

    public void unparkVehicle(String licensePlate, PaymentService paymentService, PaymentMethod paymentMethod) {
        Objects.requireNonNull(paymentService, "Payment service must not be null.");
        Objects.requireNonNull(paymentMethod, "Payment method must not be null.");

        String normalizedPlate = Vehicle.normalizePlate(licensePlate);
        ParkingTicket ticket = parkingLot.closeTicket(normalizedPlate);
        if (ticket == null) {
            throw new IllegalArgumentException("No active ticket found for vehicle: " + normalizedPlate);
        }

        double fee = paymentService.calculateFee(ticket);
        Payment payment = paymentService.processPaymentDetails(ticket, fee, paymentMethod);

        System.out.println("\n===== EXIT RECEIPT =====");
        System.out.println("Ticket ID        : " + ticket.getTicketId());
        System.out.println("Payment ID       : " + payment.getPaymentId());
        System.out.println("Vehicle          : " + normalizedPlate + " (" + ticket.getVehicle().getVehicleType() + ")");
        System.out.println("Parking Floor    : " + ticket.getFloorNumber());
        System.out.println("Parking Spot     : " + ticket.getSpot().getSpotId());
        System.out.println("Entry Time       : " + ticket.getFormattedEntryTime());
        System.out.println("Exit Time        : " + ticket.getFormattedExitTime());
        System.out.println("Duration (mins)  : " + ticket.getParkedDurationMinutes());
        System.out.printf("Parking Fee      : Rs.%.2f%n", fee);
        System.out.println("Payment Method   : " + payment.getPaymentMethod());
        System.out.println("Payment Status   : " + payment.getStatus());

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            ticket.getSpot().release();
            parkingLot.recordCompletedExit(ticket, payment);
            System.out.println("Payment Time     : " + payment.getFormattedPaymentTime());
            System.out.println("Parking Spot Released Successfully!");
        } else {
            parkingLot.reopenTicket(ticket);
            System.out.println("Failure Reason   : " + payment.getFailureReason());
            System.out.println("Ticket re-opened; vehicle remains parked at spot " + ticket.getSpot().getSpotId() + ".");
            throw new IllegalStateException("Payment failed for vehicle: " + normalizedPlate);
        }
    }

    public Optional<ParkingTicket> findParkedVehicle(String licensePlate) {
        return Optional.ofNullable(parkingLot.getActiveTicket(licensePlate));
    }

    public void displayAvailableSpots() {
        System.out.println("\n===== AVAILABLE SPOTS =====");
        for (ParkingFloor floor : parkingLot.getFloors()) {
            System.out.println("Floor " + floor.getFloorNumber() + ":");
            floor.getSpots().stream()
                    .filter(ParkingSpot::isAvailable)
                    .forEach(s -> System.out.println("  " + s.getSpotId() + " [" + s.getSpotType() + "]"));
        }
    }

    public void displayParkingStatus() {
        System.out.println("\n===== PARKING STATUS =====");
        for (ParkingFloor floor : parkingLot.getFloors()) {
            floor.displayStatus();
        }
    }

    public void displayLotSummary() {
        parkingLot.displaySummary();
    }
}
