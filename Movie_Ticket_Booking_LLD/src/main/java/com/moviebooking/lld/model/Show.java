package com.moviebooking.lld.model;

import com.moviebooking.lld.enums.SeatStatus;
import java.time.LocalDateTime;
import java.util.*;

public class Show {
    private final String showId;
    private final Movie movie;
    private final Theatre theatre;
    private final Screen screen;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final double basePrice;
    private final Map<String, ShowSeat> showSeats = new LinkedHashMap<>();

    public Show(String showId, Movie movie, Theatre theatre, Screen screen, LocalDateTime startTime, double basePrice) {
        if (basePrice <= 0) throw new IllegalArgumentException("Base price must be positive");
        this.showId = showId;
        this.movie = movie;
        this.theatre = theatre;
        this.screen = screen;
        this.startTime = startTime;
        this.endTime = startTime.plusMinutes(movie.getDurationMinutes());
        this.basePrice = basePrice;
        for (Seat seat : screen.getSeats()) {
            showSeats.put(seat.getSeatId(), new ShowSeat(seat));
        }
    }

    public ShowSeat getShowSeat(String seatId) {
        ShowSeat showSeat = showSeats.get(seatId.toUpperCase());
        if (showSeat == null) {
            throw new IllegalArgumentException("Seat " + seatId + " does not exist on screen " + screen.getName());
        }
        return showSeat;
    }

    public List<ShowSeat> getAvailableSeats() {
        return showSeats.values().stream()
                .filter(ss -> ss.getStatus() == SeatStatus.AVAILABLE)
                .toList();
    }

    public double getOccupancyRatio() {
        if (showSeats.isEmpty()) return 0.0;
        long occupied = showSeats.values().stream()
                .filter(ss -> ss.getStatus() == SeatStatus.BOOKED || ss.getStatus() == SeatStatus.LOCKED)
                .count();
        return (double) occupied / showSeats.size();
    }

    public String renderSeatMap() {
        StringBuilder sb = new StringBuilder();
        String currentRow = "";
        for (ShowSeat ss : showSeats.values()) {
            String row = ss.getSeat().getRowLabel();
            if (!row.equals(currentRow)) {
                if (!currentRow.isEmpty()) sb.append('\n');
                currentRow = row;
                sb.append("Row ").append(row).append(": ");
            }
            String tag = switch (ss.getStatus()) {
                case AVAILABLE -> "[OK]";
                case LOCKED -> "[LK]";
                case BOOKED -> "[XX]";
                case MAINTENANCE -> "[MT]";
            };
            sb.append(ss.getSeat().getSeatId()).append(tag).append(' ');
        }
        return sb.toString();
    }

    public String getShowId() { return showId; }
    public Movie getMovie() { return movie; }
    public Theatre getTheatre() { return theatre; }
    public Screen getScreen() { return screen; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public double getBasePrice() { return basePrice; }
    public Collection<ShowSeat> getAllShowSeats() { return Collections.unmodifiableCollection(showSeats.values()); }
}
