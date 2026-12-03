package model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

/**
 * Parking ticket issued upon vehicle entry and closed upon successful exit payment.
 */
public class ParkingTicket {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String ticketId;
    private final Vehicle vehicle;
    private final ParkingSpot spot;
    private final int floorNumber;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private boolean active;

    public ParkingTicket(Vehicle vehicle, ParkingSpot spot, int floorNumber) {
        this(vehicle, spot, floorNumber, LocalDateTime.now());
    }

    public ParkingTicket(Vehicle vehicle, ParkingSpot spot, int floorNumber, LocalDateTime entryTime) {
        this.ticketId    = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.vehicle     = Objects.requireNonNull(vehicle, "Vehicle must not be null.");
        this.spot        = Objects.requireNonNull(spot, "Spot must not be null.");
        this.floorNumber = floorNumber;
        this.entryTime   = Objects.requireNonNull(entryTime, "Entry time must not be null.");
        this.active      = true;
    }

    public void closeTicket() {
        closeTicket(LocalDateTime.now());
    }

    public void closeTicket(LocalDateTime exitTime) {
        Objects.requireNonNull(exitTime, "Exit time must not be null.");
        if (exitTime.isBefore(entryTime)) {
            throw new IllegalArgumentException("Exit time cannot be earlier than entry time.");
        }
        this.exitTime = exitTime;
        this.active   = false;
    }

    /**
     * Re-opens a closed ticket when exit payment fails so the vehicle remains tracked as parked.
     */
    public void reopenTicket() {
        this.exitTime = null;
        this.active   = true;
    }

    public long getParkedDurationMinutes() {
        LocalDateTime end = (exitTime != null) ? exitTime : LocalDateTime.now();
        return Math.max(0, Duration.between(entryTime, end).toMinutes());
    }

    public String getFormattedEntryTime() {
        return entryTime.format(TIME_FORMATTER);
    }

    public String getFormattedExitTime() {
        return exitTime != null ? exitTime.format(TIME_FORMATTER) : "ACTIVE";
    }

    public String getTicketId()         { return ticketId; }
    public Vehicle getVehicle()         { return vehicle; }
    public ParkingSpot getSpot()        { return spot; }
    public int getFloorNumber()         { return floorNumber; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public LocalDateTime getExitTime()  { return exitTime; }
    public boolean isActive()           { return active; }

    @Override
    public String toString() {
        return String.format("Ticket[%s | %s | Floor %d Spot %s | Entry: %s | Exit: %s | Active: %s]",
                ticketId, vehicle, floorNumber, spot.getSpotId(),
                getFormattedEntryTime(), getFormattedExitTime(), active);
    }
}
