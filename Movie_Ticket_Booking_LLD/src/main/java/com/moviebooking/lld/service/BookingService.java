package com.moviebooking.lld.service;

import com.moviebooking.lld.enums.BookingStatus;
import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.enums.PaymentStatus;
import com.moviebooking.lld.factory.PaymentStrategyFactory;
import com.moviebooking.lld.model.*;
import com.moviebooking.lld.strategy.PaymentStrategy;
import com.moviebooking.lld.strategy.PricingStrategy;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Coordinates seat locking, pricing, payment processing, ticket generation, and cancellations.
 */
public class BookingService {

    private final SeatLockService seatLockService;
    private PricingStrategy pricingStrategy;
    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final AtomicInteger bookingSequence = new AtomicInteger(1000);
    private final AtomicInteger ticketSequence = new AtomicInteger(5000);

    public BookingService(SeatLockService seatLockService, PricingStrategy pricingStrategy) {
        this.seatLockService = seatLockService;
        this.pricingStrategy = pricingStrategy;
    }

    public void setPricingStrategy(PricingStrategy pricingStrategy) {
        this.pricingStrategy = pricingStrategy;
    }

    public Booking initiateBooking(User user, Show show, List<String> seatIds) {
        List<ShowSeat> lockedSeats = seatLockService.lockSeats(show, seatIds, user.getUserId());
        double total = lockedSeats.stream()
                .mapToDouble(ss -> pricingStrategy.calculateSeatPrice(show, ss))
                .sum();
        total = Math.round(total * 100.0) / 100.0;

        String bookingId = "BK-" + bookingSequence.incrementAndGet();
        Booking booking = new Booking(bookingId, user, show, lockedSeats, total);
        bookings.put(bookingId, booking);
        return booking;
    }

    public Ticket confirmBooking(String bookingId, User user, PaymentMethod method) {
        return confirmBooking(bookingId, user, PaymentStrategyFactory.create(method));
    }

    public Ticket confirmBooking(String bookingId, User user, PaymentStrategy paymentStrategy) {
        Booking booking = getBookingOrThrow(bookingId);
        if (!booking.getUser().getUserId().equals(user.getUserId())) {
            throw new IllegalStateException("Only booking owner can confirm payment");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException("Booking " + bookingId + " is not PENDING (status: " + booking.getStatus() + ")");
        }

        Show show = booking.getShow();
        if (!seatLockService.validateLockOwnedBy(show, booking.getSeats(), user.getUserId())) {
            booking.markExpired();
            seatLockService.releaseExpiredLocks(show);
            throw new IllegalStateException("Seat lock expired for booking " + bookingId);
        }

        Payment payment = paymentStrategy.processPayment(booking.getTotalAmount());
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Payment failed (" + payment.getTransactionRef() + "); seats remain temporarily locked until TTL expiry");
        }

        for (ShowSeat ss : booking.getSeats()) {
            ss.confirmBooking();
        }
        seatLockService.clearLocksOnConfirm(show, booking.getSeats());
        booking.confirm(payment);

        String ticketId = "TKT-" + ticketSequence.incrementAndGet();
        Ticket ticket = new Ticket(ticketId, booking);
        tickets.put(ticketId, ticket);
        return ticket;
    }

    public Booking cancelBooking(String bookingId, User user) {
        Booking booking = getBookingOrThrow(bookingId);
        if (!booking.getUser().getUserId().equals(user.getUserId())) {
            throw new IllegalStateException("Only booking owner can cancel");
        }
        BookingStatus previous = booking.getStatus();
        booking.cancel();

        Show show = booking.getShow();
        if (previous == BookingStatus.PENDING) {
            seatLockService.unlockSeats(show, booking.getSeats(), user.getUserId());
        } else if (previous == BookingStatus.CONFIRMED) {
            for (ShowSeat ss : booking.getSeats()) {
                ss.cancelBooking();
            }
        }
        return booking;
    }

    public int expireStalePendingBookings(Show show) {
        int released = seatLockService.releaseExpiredLocks(show);
        for (Booking b : bookings.values()) {
            if (b.getShow().getShowId().equals(show.getShowId())
                    && b.getStatus() == BookingStatus.PENDING
                    && !seatLockService.validateLockOwnedBy(show, b.getSeats(), b.getUser().getUserId())) {
                b.markExpired();
            }
        }
        return released;
    }

    public Booking getBookingOrThrow(String bookingId) {
        Booking booking = bookings.get(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found: " + bookingId);
        }
        return booking;
    }

    public List<Booking> listBookingsForUser(String userId) {
        return bookings.values().stream()
                .filter(b -> b.getUser().getUserId().equals(userId))
                .toList();
    }
}
