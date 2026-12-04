package com.moviebooking.lld;

import com.moviebooking.lld.enums.PaymentMethod;
import com.moviebooking.lld.enums.SeatType;
import com.moviebooking.lld.model.*;
import com.moviebooking.lld.service.BookingService;
import com.moviebooking.lld.service.MovieBookingSystem;
import com.moviebooking.lld.service.SeatLockService;
import com.moviebooking.lld.strategy.CardPaymentStrategy;
import com.moviebooking.lld.strategy.DynamicSurgePricingStrategy;
import com.moviebooking.lld.strategy.StandardPricingStrategy;

import java.time.LocalDateTime;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        // 1. Initialize Singleton MovieBookingSystem
        MovieBookingSystem system = MovieBookingSystem.getInstance();

        Movie interstellar = new Movie("MOV-1", "Interstellar", "Sci-Fi", 169, "English", "UA");
        Movie vikram = new Movie("MOV-2", "Vikram", "Action", 175, "Tamil", "UA");
        system.registerMovie(interstellar);
        system.registerMovie(vikram);

        Screen imaxScreen = new Screen("SCR-1", "IMAX Laser");
        imaxScreen.addRow("A", 5, SeatType.REGULAR);
        imaxScreen.addRow("B", 5, SeatType.PREMIUM);
        imaxScreen.addRow("C", 4, SeatType.VIP);
        imaxScreen.addRow("D", 2, SeatType.RECLINER);

        Theatre pvrChennai = new Theatre("TH-1", "PVR Palazzo Nexus", "Chennai");
        pvrChennai.addScreen(imaxScreen);
        system.registerTheatre(pvrChennai);

        Show eveningShow = new Show(
                "SH-101",
                interstellar,
                pvrChennai,
                imaxScreen,
                LocalDateTime.now().plusDays(1).withHour(19).withMinute(30),
                250.00
        );
        eveningShow.getShowSeat("A5").markUnderMaintenance();
        system.scheduleShow(eveningShow);

        // 2. Search shows in Chennai
        System.out.println("=== Shows in Chennai ===");
        system.searchShows("Chennai", "Interstellar").forEach(s ->
                System.out.println(s.getShowId() + " -> " + s.getMovie() + " @ " + s.getTheatre()));

        System.out.println("\n=== Initial Seat Map ===");
        System.out.println(eveningShow.renderSeatMap());

        // 3. Users & Services (5-minute seat lock TTL)
        User vishal = new User("USR-1", "Vishal K", "vishal@example.com", "+91-90000-11111");
        User aishwariya = new User("USR-2", "Aishwariya J", "aishwariya@example.com", "+91-90000-22222");

        SeatLockService lockService = new SeatLockService(300);
        BookingService bookingService = new BookingService(lockService, new StandardPricingStrategy());

        // 4. User 1 locks VIP seats C1, C2
        Booking booking1 = bookingService.initiateBooking(vishal, eveningShow, List.of("C1", "C2"));
        System.out.println("\nLocked C1 & C2 for Vishal -> " + booking1.getBookingId() + " | Total: " + booking1.getTotalAmount());
        System.out.println(eveningShow.renderSeatMap());

        // 5. Concurrent user tries to book overlapping seat C2 -> rejected atomically (C3 stays unlocked!)
        try {
            bookingService.initiateBooking(aishwariya, eveningShow, List.of("C2", "C3"));
        } catch (IllegalStateException ex) {
            System.out.println("\nConcurrent booking blocked cleanly: " + ex.getMessage());
        }

        // 6. Simulate failed card payment -> seat stays safely locked for retry, then succeeds via UPI
        try {
            bookingService.confirmBooking(booking1.getBookingId(), vishal, new CardPaymentStrategy(false));
        } catch (IllegalStateException ex) {
            System.out.println("Payment failure handled: " + ex.getMessage());
        }

        Ticket ticket1 = bookingService.confirmBooking(booking1.getBookingId(), vishal, PaymentMethod.UPI);
        System.out.println("Confirmed Ticket -> " + ticket1);

        // 7. Switch to Dynamic Surge Pricing for User 2 booking Recliner D1
        bookingService.setPricingStrategy(new DynamicSurgePricingStrategy());
        Booking booking2 = bookingService.initiateBooking(aishwariya, eveningShow, List.of("D1"));
        Ticket ticket2 = bookingService.confirmBooking(booking2.getBookingId(), aishwariya, PaymentMethod.CARD);
        System.out.println("\nDynamic Surge Booking -> " + ticket2);

        // 8. Cancel Booking 1 -> seats C1, C2 return to AVAILABLE and payment REFUNDED
        Booking cancelled = bookingService.cancelBooking(booking1.getBookingId(), vishal);
        System.out.println("\nCancelled " + cancelled.getBookingId() + " | Payment Status: " + cancelled.getPayment().getStatus());
        System.out.println("\n=== Final Seat Map ===");
        System.out.println(eveningShow.renderSeatMap());
    }
}
