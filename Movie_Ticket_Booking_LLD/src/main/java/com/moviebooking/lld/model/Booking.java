package com.moviebooking.lld.model;

import com.moviebooking.lld.enums.BookingStatus;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class Booking {
    private final String bookingId;
    private final User user;
    private final Show show;
    private final List<ShowSeat> seats;
    private final double totalAmount;
    private BookingStatus status;
    private Payment payment;
    private final LocalDateTime createdAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime cancelledAt;

    public Booking(String bookingId, User user, Show show, List<ShowSeat> seats, double totalAmount) {
        this.bookingId = bookingId;
        this.user = user;
        this.show = show;
        this.seats = List.copyOf(seats);
        this.totalAmount = totalAmount;
        this.status = BookingStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public void confirm(Payment payment) {
        if (this.status != BookingStatus.PENDING) {
            throw new IllegalStateException("Only PENDING booking can be confirmed");
        }
        this.payment = payment;
        this.status = BookingStatus.CONFIRMED;
        this.confirmedAt = LocalDateTime.now();
    }

    public void cancel() {
        if (this.status == BookingStatus.CANCELLED || this.status == BookingStatus.EXPIRED) {
            throw new IllegalStateException("Booking is already " + this.status);
        }
        this.status = BookingStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
        if (this.payment != null) {
            this.payment.markRefunded();
        }
    }

    public void markExpired() {
        if (this.status == BookingStatus.PENDING) {
            this.status = BookingStatus.EXPIRED;
        }
    }

    public String getBookingId() { return bookingId; }
    public User getUser() { return user; }
    public Show getShow() { return show; }
    public List<ShowSeat> getSeats() { return Collections.unmodifiableList(seats); }
    public double getTotalAmount() { return totalAmount; }
    public BookingStatus getStatus() { return status; }
    public Payment getPayment() { return payment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
}
