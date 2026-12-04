# Movie Ticket Booking System — Low-Level Design (LLD)

A modular, thread-safe **Movie Ticket Booking System** implemented in **Java 17** using **OOP principles**, **SOLID design**, and classic **GoF design patterns** (**Singleton**, **Strategy**, **Factory**), backed by **JUnit 5** unit and concurrency tests.

---

## 1. Functional Requirements Covered

- **Multi-City Theatre & Show Catalog**: Manage movies, theatres across cities, multiple screens per theatre, and scheduled shows with search by city and movie title.
- **Categorized Seat Map**: Typed seats (`REGULAR`, `PREMIUM`, `VIP`, `RECLINER`) with price multipliers and maintenance toggle (`MAINTENANCE`).
- **Thread-Safe Seat Locking & Concurrency Control**:
  - Atomic all-or-nothing multi-seat lock acquisition (`SeatLockService`) using `ConcurrentHashMap` and synchronized `ShowSeat` state transitions (`AVAILABLE → LOCKED → BOOKED`).
  - Partial-conflict rollback: if a user requests `[A3, A1]` and `A1` is taken, `A3` is automatically rolled back to `AVAILABLE`.
  - Configurable TTL lock expiration that automatically frees abandoned `LOCKED` seats and marks stale `PENDING` bookings `EXPIRED`.
- **Pluggable Pricing & Payment Flows**:
  - `StandardPricingStrategy`: `basePrice × seatTypeMultiplier`.
  - `DynamicSurgePricingStrategy`: applies weekend, evening-show, and high-occupancy (`>= 70%`) surge pricing.
  - `PaymentStrategyFactory`: `CARD`, `UPI`, `WALLET`, `NET_BANKING` with payment failure handling and refund support.
- **Ticketing & Cancellation**: Confirmed bookings issue a `Ticket` (`TKT-XXXX`); cancellations transition `Booking` to `CANCELLED`, mark payment `REFUNDED`, and release `BOOKED` seats back to `AVAILABLE`.

---

## 2. Architecture & Class Diagram

```mermaid
classDiagram
    class MovieBookingSystem {
        <<Singleton>>
        +getInstance() MovieBookingSystem
        +registerMovie(Movie)
        +registerTheatre(Theatre)
        +scheduleShow(Show)
        +searchShows(city, title) List~Show~
    }

    class BookingService {
        +initiateBooking(User, Show, seatIds) Booking
        +confirmBooking(bookingId, User, PaymentMethod) Ticket
        +cancelBooking(bookingId, User) Booking
        +expireStalePendingBookings(Show) int
    }

    class SeatLockService {
        -long lockTtlSeconds
        +lockSeats(Show, seatIds, userId) List~ShowSeat~
        +validateLockOwnedBy(Show, seats, userId) boolean
        +releaseExpiredLocks(Show) int
    }

    class PricingStrategy {
        <<interface>>
        +calculateSeatPrice(Show, ShowSeat) double
    }

    class PaymentStrategy {
        <<interface>>
        +processPayment(double) Payment
    }

    class Show {
        -String showId
        -double basePrice
        +getShowSeat(seatId) ShowSeat
        +getOccupancyRatio() double
        +renderSeatMap() String
    }

    class ShowSeat {
        -Seat seat
        -SeatStatus status
        +tryLock() boolean
        +confirmBooking()
        +releaseLock()
        +cancelBooking()
    }

    MovieBookingSystem --> Show
    Show *-- ShowSeat
    BookingService --> SeatLockService
    BookingService --> PricingStrategy
    BookingService --> PaymentStrategy
    BookingService --> Booking
    Booking --> Ticket
```

---

## 3. Package Structure

```text
Movie_Ticket_Booking_LLD/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/java/com/moviebooking/lld/
    │   ├── Main.java
    │   ├── enums/
    │   │   ├── BookingStatus.java
    │   │   ├── PaymentMethod.java
    │   │   ├── PaymentStatus.java
    │   │   ├── SeatStatus.java
    │   │   └── SeatType.java
    │   ├── factory/
    │   │   └── PaymentStrategyFactory.java
    │   ├── model/
    │   │   ├── Booking.java
    │   │   ├── Movie.java
    │   │   ├── Payment.java
    │   │   ├── Screen.java
    │   │   ├── Seat.java
    │   │   ├── SeatLock.java
    │   │   ├── Show.java
    │   │   ├── ShowSeat.java
    │   │   ├── Theatre.java
    │   │   ├── Ticket.java
    │   │   └── User.java
    │   ├── service/
    │   │   ├── BookingService.java
    │   │   ├── MovieBookingSystem.java
    │   │   └── SeatLockService.java
    │   └── strategy/
    │       ├── CardPaymentStrategy.java
    │       ├── DynamicSurgePricingStrategy.java
    │       ├── PaymentStrategy.java
    │       ├── PricingStrategy.java
    │       ├── StandardPricingStrategy.java
    │       ├── UpiPaymentStrategy.java
    │       └── WalletPaymentStrategy.java
    └── test/java/com/moviebooking/lld/
        └── MovieBookingSystemTest.java
```

---

## 4. How to Build, Run & Test

Requires **Java 17+** and **Maven 3.9+**.

```bash
# Run unit & multi-threaded concurrency tests
mvn test

# Compile and run the end-to-end simulation
mvn compile
java -cp target/classes com.moviebooking.lld.Main
```
