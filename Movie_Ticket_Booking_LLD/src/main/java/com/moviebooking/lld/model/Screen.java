package com.moviebooking.lld.model;

import com.moviebooking.lld.enums.SeatType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Screen {
    private final String screenId;
    private final String name;
    private final List<Seat> seats = new ArrayList<>();

    public Screen(String screenId, String name) {
        this.screenId = screenId;
        this.name = name;
    }

    public void addSeat(Seat seat) {
        seats.add(seat);
    }

    public void addRow(String rowLabel, int count, SeatType seatType) {
        for (int i = 1; i <= count; i++) {
            seats.add(new Seat(rowLabel, i, seatType));
        }
    }

    public String getScreenId() { return screenId; }
    public String getName() { return name; }
    public List<Seat> getSeats() { return Collections.unmodifiableList(seats); }
}
