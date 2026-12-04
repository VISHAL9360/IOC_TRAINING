package com.moviebooking.lld.model;

import com.moviebooking.lld.enums.SeatStatus;

public class ShowSeat {
    private final Seat seat;
    private SeatStatus status;

    public ShowSeat(Seat seat) {
        this.seat = seat;
        this.status = SeatStatus.AVAILABLE;
    }

    public Seat getSeat() { return seat; }

    public synchronized SeatStatus getStatus() {
        return status;
    }

    public synchronized boolean tryLock() {
        if (status != SeatStatus.AVAILABLE) {
            return false;
        }
        this.status = SeatStatus.LOCKED;
        return true;
    }

    public synchronized void confirmBooking() {
        if (status != SeatStatus.LOCKED) {
            throw new IllegalStateException("Seat " + seat.getSeatId() + " must be LOCKED before confirming (was " + status + ")");
        }
        this.status = SeatStatus.BOOKED;
    }

    public synchronized void releaseLock() {
        if (status == SeatStatus.LOCKED) {
            this.status = SeatStatus.AVAILABLE;
        }
    }

    public synchronized void cancelBooking() {
        if (status == SeatStatus.BOOKED) {
            this.status = SeatStatus.AVAILABLE;
        }
    }

    public synchronized void markUnderMaintenance() {
        if (status != SeatStatus.AVAILABLE) {
            throw new IllegalStateException("Only AVAILABLE seats can enter maintenance");
        }
        this.status = SeatStatus.MAINTENANCE;
    }
}
