package com.moviebooking.lld;

import com.moviebooking.lld.enums.BookingStatus;
import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.enums.PaymentStatus;
import com.moviebooking.lld.enums.SeatStatus;
import com.moviebooking.lld.enums.SeatType;
import com.moviebooking.lld.model.*;
import com.moviebooking.lld.service.BookingService;
import com.moviebooking.lld.service.MovieBookingSystem;
import com.moviebooking.lld.service.SeatLockService;
import com.moviebooking.lld.strategy.CardPaymentStrategy;
import com.moviebooking.lld.strategy.DynamicSurgePricingStrategy;
import com.moviebooking.lld.strategy.StandardPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MovieBookingSystemTest {

    private Show show;
    private User user1;
    private User user2;

    @BeforeEach
    void setUp() {
        MovieBookingSystem.getInstance().clearForTest();

        Movie movie = new Movie("M1", "Inception", "Sci-Fi", 148, "English", "UA");
        Screen screen = new Screen("SC1", "Screen 1");
        screen.addRow("A", 4, SeatType.REGULAR);
        screen.addRow("B", 3, SeatType.VIP);

        Theatre theatre = new Theatre("T1", "PVR Grand", "Chennai");
        theatre.addScreen(screen);

        show = new Show("SH1", movie, theatre, screen,
                LocalDateTime.of(2026, 12, 5, 19, 0), 200.00);

        MovieBookingSystem.getInstance().registerMovie(movie);
        MovieBookingSystem.getInstance().registerTheatre(theatre);
        MovieBookingSystem.getInstance().scheduleShow(show);

        user1 = new User("U1", "Vishal", "vishal@test.com", "9999900001");
        user2 = new User("U2", "Aishwariya", "aish@test.com", "9999900002");
    }

    @Test
    void concurrentUsersAttemptingSameSeatOnlyOneSucceeds() throws Exception {
        BookingService bookingService = new BookingService(new SeatLockService(300), new StandardPricingStrategy());
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            pool.submit(() -> {
                try {
                    startGate.await();
                    User u = new User("U-" + idx, "User " + idx, "u" + idx + "@test.com", "123");
                    bookingService.initiateBooking(u, show, List.of("A1", "A2"));
                    successes.incrementAndGet();
                } catch (IllegalStateException ex) {
                    conflicts.incrementAndGet();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        startGate.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

        assertEquals(1, successes.get());
        assertEquals(3, conflicts.get());
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A2").getStatus());
    }

    @Test
    void partialLockFailureRollsBackEntireBatchAtomically() {
        BookingService bookingService = new BookingService(new SeatLockService(300), new StandardPricingStrategy());
        bookingService.initiateBooking(user1, show, List.of("A1"));

        // User 2 requests [A3, A1] -> fails on A1 and A3 must remain AVAILABLE
        assertThrows(IllegalStateException.class, () ->
                bookingService.initiateBooking(user2, show, List.of("A3", "A1")));

        assertEquals(SeatStatus.AVAILABLE, show.getShowSeat("A3").getStatus());
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void expiredSeatLocksReleaseSeatsAndExpirePendingBooking() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-05T10:00:00Z"));
        SeatLockService lockService = new SeatLockService(120, clock);
        BookingService bookingService = new BookingService(lockService, new StandardPricingStrategy());

        Booking pending = bookingService.initiateBooking(user1, show, List.of("B1"));
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("B1").getStatus());

        // Advance time past 120s TTL
        clock.advanceSeconds(121);
        bookingService.expireStalePendingBookings(show);

        assertEquals(BookingStatus.EXPIRED, pending.getStatus());
        assertEquals(SeatStatus.AVAILABLE, show.getShowSeat("B1").getStatus());

        // Another user can now book B1
        Booking next = bookingService.initiateBooking(user2, show, List.of("B1"));
        assertEquals(BookingStatus.PENDING, next.getStatus());
    }

    @Test
    void paymentFailureThenSuccessAndCancellationRefundsAndReleasesSeats() {
        BookingService bookingService = new BookingService(new SeatLockService(300), new StandardPricingStrategy());
        Booking booking = bookingService.initiateBooking(user1, show, List.of("B1", "B2"));
        assertEquals(720.00, booking.getTotalAmount()); // 2 * 200 * 1.8 (VIP)

        assertThrows(IllegalStateException.class, () ->
                bookingService.confirmBooking(booking.getBookingId(), user1, new CardPaymentStrategy(false)));
        assertEquals(BookingStatus.PENDING, booking.getStatus());

        Ticket ticket = bookingService.confirmBooking(booking.getBookingId(), user1, PaymentMethod.UPI);
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("B1").getStatus());
        assertEquals(List.of("B1", "B2"), ticket.getSeatIds());

        Booking cancelled = bookingService.cancelBooking(booking.getBookingId(), user1);
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        assertEquals(PaymentStatus.REFUNDED, cancelled.getPayment().getStatus());
        assertEquals(SeatStatus.AVAILABLE, show.getShowSeat("B1").getStatus());
        assertEquals(SeatStatus.AVAILABLE, show.getShowSeat("B2").getStatus());
    }

    @Test
    void dynamicSurgePricingAppliesWeekendAndEveningMultipliers() {
        // 2026-12-05 is Saturday 19:00 -> weekend (1.15) * evening (1.10)
        BookingService bookingService = new BookingService(new SeatLockService(300), new DynamicSurgePricingStrategy());
        Booking booking = bookingService.initiateBooking(user1, show, List.of("A1")); // base 200 * 1.0 * 1.15 * 1.10 = 253.00
        assertEquals(253.00, booking.getTotalAmount());
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant initial) {
            this.current = initial;
        }

        void advanceSeconds(long seconds) {
            this.current = this.current.plusSeconds(seconds);
        }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return current; }
    }
}
