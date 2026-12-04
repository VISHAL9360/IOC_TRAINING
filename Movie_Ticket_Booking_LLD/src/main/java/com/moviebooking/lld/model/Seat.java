package com.moviebooking.lld.model;

import com.moviebooking.lld.enums.SeatType;

public class Seat {
    private final String seatId;
    private final String rowLabel;
    private final int seatNumber;
    private final SeatType seatType;

    public Seat(String rowLabel, int seatNumber, SeatType seatType) {
        if (rowLabel == null || rowLabel.isBlank()) throw new IllegalArgumentException("Row label required");
        if (seatNumber <= 0) throw new IllegalArgumentException("Seat number must be positive");
        this.rowLabel = rowLabel.toUpperCase();
        this.seatNumber = seatNumber;
        this.seatType = seatType;
        this.seatId = this.rowLabel + seatNumber;
    }

    public String getSeatId() { return seatId; }
    public String getRowLabel() { return rowLabel; }
    public int getSeatNumber() { return seatNumber; }
    public SeatType getSeatType() { return seatType; }

    @Override
    public String toString() {
        return seatId + " (" + seatType + ")";
    }
}
