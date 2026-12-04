package com.moviebooking.lld.model;

import java.time.LocalDateTime;
import java.util.List;

public class Ticket {
    private final String ticketId;
    private final String bookingId;
    private final String customerName;
    private final String movieTitle;
    private final String theatreName;
    private final String screenName;
    private final LocalDateTime showTime;
    private final List<String> seatIds;
    private final double totalPaid;
    private final LocalDateTime issuedAt;

    public Ticket(String ticketId, Booking booking) {
        this.ticketId = ticketId;
        this.bookingId = booking.getBookingId();
        this.customerName = booking.getUser().getName();
        this.movieTitle = booking.getShow().getMovie().getTitle();
        this.theatreName = booking.getShow().getTheatre().getName();
        this.screenName = booking.getShow().getScreen().getName();
        this.showTime = booking.getShow().getStartTime();
        this.seatIds = booking.getSeats().stream().map(s -> s.getSeat().getSeatId()).toList();
        this.totalPaid = booking.getTotalAmount();
        this.issuedAt = LocalDateTime.now();
    }

    public String getTicketId() { return ticketId; }
    public String getBookingId() { return bookingId; }
    public String getCustomerName() { return customerName; }
    public String getMovieTitle() { return movieTitle; }
    public String getTheatreName() { return theatreName; }
    public String getScreenName() { return screenName; }
    public LocalDateTime getShowTime() { return showTime; }
    public List<String> getSeatIds() { return seatIds; }
    public double getTotalPaid() { return totalPaid; }
    public LocalDateTime getIssuedAt() { return issuedAt; }

    @Override
    public String toString() {
        return String.format(
                "Ticket[%s | Booking=%s | Customer=%s | Movie=%s | %s (%s) | Show=%s | Seats=%s | Total=%.2f]",
                ticketId, bookingId, customerName, movieTitle, theatreName, screenName, showTime, seatIds, totalPaid);
    }
}
