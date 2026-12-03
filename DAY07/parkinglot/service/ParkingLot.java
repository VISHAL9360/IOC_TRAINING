package service;

import model.ParkingFloor;
import model.ParkingSpot;
import model.ParkingTicket;
import model.Payment;
import model.Vehicle;
import strategy.ParkingStrategy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe Singleton facade managing floors, spots, active/completed tickets, and payments.
 */
public class ParkingLot {

    private static volatile ParkingLot instance;

    private final String name;
    private final List<ParkingFloor> floors;
    private final Map<String, ParkingTicket> activeTickets;
    private final Map<String, Integer> spotFloorMap;
    private final List<ParkingTicket> completedTickets;
    private final List<Payment> paymentHistory;

    private ParkingLot(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Parking lot name must not be blank.");
        }
        this.name             = name.trim();
        this.floors           = new CopyOnWriteArrayList<>();
        this.activeTickets    = new ConcurrentHashMap<>();
        this.spotFloorMap     = new ConcurrentHashMap<>();
        this.completedTickets = Collections.synchronizedList(new ArrayList<>());
        this.paymentHistory   = Collections.synchronizedList(new ArrayList<>());
    }

    /**
     * Thread-safe Singleton accessor using double-checked locking.
     */
    public static ParkingLot getInstance(String name) {
        if (instance == null) {
            synchronized (ParkingLot.class) {
                if (instance == null) {
                    instance = new ParkingLot(name);
                }
            }
        }
        return instance;
    }

    /** Resets the singleton instance (for testing and fresh demo runs). */
    public static synchronized void reset() {
        instance = null;
    }

    public synchronized void addFloor(ParkingFloor floor) {
        Objects.requireNonNull(floor, "Floor must not be null.");
        boolean exists = floors.stream().anyMatch(f -> f.getFloorNumber() == floor.getFloorNumber());
        if (exists) {
            throw new IllegalArgumentException("Floor " + floor.getFloorNumber() + " already exists.");
        }
        floors.add(floor);
    }

    public synchronized void addSpot(int floorNumber, ParkingSpot spot) {
        Objects.requireNonNull(spot, "Spot must not be null.");
        String spotKey = spot.getSpotId().toUpperCase(Locale.ROOT);
        if (spotFloorMap.containsKey(spotKey)) {
            throw new IllegalArgumentException("Spot ID " + spot.getSpotId() + " already exists in the lot.");
        }
        ParkingFloor floor = floors.stream()
                .filter(f -> f.getFloorNumber() == floorNumber)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Floor " + floorNumber + " not found."));
        floor.addSpot(spot);
        spotFloorMap.put(spotKey, floorNumber);
    }

    public Optional<ParkingSpot> findAvailableSpot(Vehicle vehicle, ParkingStrategy strategy) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null.");
        Objects.requireNonNull(strategy, "Parking strategy must not be null.");
        return strategy.findSpot(floors, vehicle);
    }

    public synchronized ParkingTicket generateTicket(Vehicle vehicle, ParkingSpot spot) {
        return generateTicket(vehicle, spot, LocalDateTime.now());
    }

    public synchronized ParkingTicket generateTicket(Vehicle vehicle, ParkingSpot spot, LocalDateTime entryTime) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null.");
        Objects.requireNonNull(spot, "Spot must not be null.");
        String plate = vehicle.getLicensePlate();
        if (activeTickets.containsKey(plate)) {
            throw new IllegalStateException("Vehicle " + plate + " already has an active ticket.");
        }
        Integer floorNumber = spotFloorMap.get(spot.getSpotId().toUpperCase(Locale.ROOT));
        if (floorNumber == null) {
            throw new IllegalArgumentException("Spot " + spot.getSpotId() + " is not registered in this lot.");
        }

        spot.park(vehicle);
        ParkingTicket ticket = new ParkingTicket(vehicle, spot, floorNumber, entryTime);
        activeTickets.put(plate, ticket);
        return ticket;
    }

    public ParkingTicket getActiveTicket(String licensePlate) {
        return activeTickets.get(Vehicle.normalizePlate(licensePlate));
    }

    public boolean hasActiveTicket(String licensePlate) {
        return activeTickets.containsKey(Vehicle.normalizePlate(licensePlate));
    }

    public synchronized ParkingTicket closeTicket(String licensePlate) {
        ParkingTicket ticket = activeTickets.remove(Vehicle.normalizePlate(licensePlate));
        if (ticket != null) {
            ticket.closeTicket();
        }
        return ticket;
    }

    public synchronized void reopenTicket(ParkingTicket ticket) {
        Objects.requireNonNull(ticket, "Ticket must not be null.");
        ticket.reopenTicket();
        activeTickets.put(ticket.getVehicle().getLicensePlate(), ticket);
    }

    public synchronized void recordCompletedExit(ParkingTicket ticket, Payment payment) {
        Objects.requireNonNull(ticket, "Ticket must not be null.");
        Objects.requireNonNull(payment, "Payment must not be null.");
        completedTickets.add(ticket);
        paymentHistory.add(payment);
    }

    public Optional<ParkingSpot> findSpotById(String spotId) {
        if (spotId == null || spotId.isBlank()) {
            return Optional.empty();
        }
        String normalized = spotId.trim();
        return floors.stream()
                .flatMap(f -> f.getSpots().stream())
                .filter(s -> s.getSpotId().equalsIgnoreCase(normalized))
                .findFirst();
    }

    public double getTotalRevenue() {
        synchronized (paymentHistory) {
            return paymentHistory.stream()
                    .mapToDouble(Payment::getAmount)
                    .sum();
        }
    }

    public int getTotalSpots() {
        return floors.stream().mapToInt(ParkingFloor::getTotalSpots).sum();
    }

    public long getTotalAvailableSpots() {
        return floors.stream().mapToLong(ParkingFloor::getTotalAvailableSpots).sum();
    }

    public int getActiveVehicleCount() {
        return activeTickets.size();
    }

    public List<ParkingTicket> getCompletedTickets() {
        synchronized (completedTickets) {
            return List.copyOf(completedTickets);
        }
    }

    public List<Payment> getPaymentHistory() {
        synchronized (paymentHistory) {
            return List.copyOf(paymentHistory);
        }
    }

    public void displaySummary() {
        System.out.println("\n===== PARKING LOT SUMMARY (" + name + ") =====");
        System.out.println("Total Floors      : " + floors.size());
        System.out.println("Total Spots       : " + getTotalSpots());
        System.out.println("Available Spots   : " + getTotalAvailableSpots());
        System.out.println("Active Vehicles   : " + getActiveVehicleCount());
        System.out.println("Completed Exits   : " + completedTickets.size());
        System.out.printf("Total Revenue     : Rs.%.2f%n", getTotalRevenue());
    }

    public List<ParkingFloor> getFloors() { return Collections.unmodifiableList(floors); }
    public String getName()               { return name; }
}
