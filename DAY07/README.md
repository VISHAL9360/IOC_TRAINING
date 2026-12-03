# DAY 07 — Parking Lot Low-Level Design (LLD)

A modular, thread-safe **Parking Lot Management System** implemented in Java using object-oriented design principles, **SOLID** architecture, and classic GoF design patterns (**Singleton**, **Factory**, and **Strategy**).

---

## 1. Requirements Overview

### Functional Requirements
- **Multi-floor, multi-spot layout**: Configure floors with typed parking spots (`BIKE_SPOT`, `COMPACT_SPOT`, `LARGE_SPOT`).
- **Vehicle hierarchy**: Support `BIKE`, `CAR`, and `TRUCK` with normalized license plates and optional color metadata.
- **Size-compatible allocation**:
  - `BIKE` → fits in `BIKE_SPOT`, `COMPACT_SPOT`, or `LARGE_SPOT`
  - `CAR` → fits in `COMPACT_SPOT` or `LARGE_SPOT`
  - `TRUCK` → fits only in `LARGE_SPOT`
- **Pluggable spot allocation strategies**:
  - `FirstAvailableSpotStrategy`: picks the first compatible available spot across floors.
  - `BestFitSpotStrategy`: picks the smallest compatible spot (`BIKE_SPOT` before `COMPACT_SPOT` before `LARGE_SPOT`) to preserve larger spots.
- **Ticketing & Exit Billing**:
  - Issues unique `TKT-XXXXXXXX` tickets with entry timestamps.
  - Calculates duration-based fees (minimum 1 hour, rounded up) using either flat (`HourlyPricingStrategy`) or tiered (`VehicleTypePricingStrategy`) rates.
  - Supports multiple payment methods (`CASH`, `CARD`, `UPI`) and generates `PAY-XXXXXXXX` receipts.
- **Spot Maintenance & Failure Recovery**:
  - Spots can be toggled into `MAINTENANCE` status (if unoccupied) and back to `AVAILABLE`.
  - If an exit payment fails, the ticket is automatically re-opened and the spot stays `OCCUPIED` until payment succeeds.
- **Operational Reporting**: Per-floor availability breakdown, vehicle lookup by license plate, completed ticket history, and total revenue summary.

### Non-Functional & Concurrency Details
- **Thread-safe Singleton**: `ParkingLot` uses `volatile` + double-checked locking (`getInstance`).
- **Concurrent collections & synchronized transitions**: `ConcurrentHashMap` / `CopyOnWriteArrayList` paired with synchronized `ParkingSpot.park` / `release` and atomic spot-selection + ticket generation in `ParkingService.parkVehicle`.
- **Defensive validation**: Guards against blank plates, duplicate spots/floors, double-parking the same vehicle, oversized vehicles in smaller spots, and invalid exit timestamps.

---

## 2. Package Structure

```text
DAY07/
├── README.md
└── parkinglot/
    ├── .gitignore
    ├── Main.java
    ├── enums/
    │   ├── PaymentMethod.java
    │   ├── PaymentStatus.java
    │   ├── SpotStatus.java
    │   ├── SpotType.java
    │   └── VehicleType.java
    ├── factory/
    │   └── VehicleFactory.java
    ├── model/
    │   ├── Bike.java
    │   ├── Car.java
    │   ├── ParkingFloor.java
    │   ├── ParkingSpot.java
    │   ├── ParkingTicket.java
    │   ├── Payment.java
    │   ├── Truck.java
    │   └── Vehicle.java
    ├── service/
    │   ├── ParkingLot.java
    │   ├── ParkingService.java
    │   └── PaymentService.java
    └── strategy/
        ├── BestFitSpotStrategy.java
        ├── FirstAvailableSpotStrategy.java
        ├── HourlyPricingStrategy.java
        ├── ParkingStrategy.java
        ├── PricingStrategy.java
        └── VehicleTypePricingStrategy.java
```

---

## 3. Class Diagram

```mermaid
classDiagram
    class Vehicle {
        <<abstract>>
        -String licensePlate
        -VehicleType vehicleType
        -String color
        +normalizePlate(String) String
    }
    class Bike
    class Car
    class Truck
    Vehicle <|-- Bike
    Vehicle <|-- Car
    Vehicle <|-- Truck

    class VehicleFactory {
        +create(VehicleType, String) Vehicle
        +create(VehicleType, String, String) Vehicle
    }
    VehicleFactory ..> Vehicle : creates

    class ParkingLot {
        <<Singleton>>
        -ParkingLot instance
        -List~ParkingFloor~ floors
        -Map~String, ParkingTicket~ activeTickets
        -List~ParkingTicket~ completedTickets
        -List~Payment~ paymentHistory
        +getInstance(String) ParkingLot
        +generateTicket(Vehicle, ParkingSpot, LocalDateTime) ParkingTicket
        +closeTicket(String) ParkingTicket
        +reopenTicket(ParkingTicket) void
        +getTotalRevenue() double
    }

    class ParkingFloor {
        -int floorNumber
        -List~ParkingSpot~ spots
        +addSpot(ParkingSpot) void
        +countAvailable(SpotType) long
        +displayStatus() void
    }

    class ParkingSpot {
        -String spotId
        -SpotType spotType
        -SpotStatus status
        -Vehicle parkedVehicle
        +canFit(VehicleType) boolean
        +park(Vehicle) void
        +release() void
        +markUnderMaintenance() void
    }

    class ParkingTicket {
        -String ticketId
        -Vehicle vehicle
        -ParkingSpot spot
        -int floorNumber
        -LocalDateTime entryTime
        -LocalDateTime exitTime
        -boolean active
        +closeTicket() void
        +reopenTicket() void
        +getParkedDurationMinutes() long
    }

    class Payment {
        -String paymentId
        -String ticketId
        -double amount
        -PaymentMethod paymentMethod
        -PaymentStatus status
        -LocalDateTime paymentTime
        +markSuccess() void
        +markFailed(String) void
    }

    class ParkingStrategy {
        <<interface>>
        +findSpot(List~ParkingFloor~, Vehicle) Optional~ParkingSpot~
    }
    class FirstAvailableSpotStrategy
    class BestFitSpotStrategy
    ParkingStrategy <|.. FirstAvailableSpotStrategy
    ParkingStrategy <|.. BestFitSpotStrategy

    class PricingStrategy {
        <<interface>>
        +calculateFee(ParkingTicket) double
    }
    class HourlyPricingStrategy
    class VehicleTypePricingStrategy
    PricingStrategy <|.. HourlyPricingStrategy
    PricingStrategy <|.. VehicleTypePricingStrategy

    class ParkingService {
        -ParkingLot parkingLot
        -ParkingStrategy parkingStrategy
        +parkVehicle(Vehicle) ParkingTicket
        +unparkVehicle(String, PaymentService, PaymentMethod) void
    }
    class PaymentService {
        -PricingStrategy pricingStrategy
        +calculateFee(ParkingTicket) double
        +processPaymentDetails(ParkingTicket, double, PaymentMethod) Payment
    }

    ParkingLot "1" *-- "*" ParkingFloor
    ParkingFloor "1" *-- "*" ParkingSpot
    ParkingLot "1" o-- "*" ParkingTicket
    ParkingLot "1" o-- "*" Payment
    ParkingTicket --> Vehicle
    ParkingTicket --> ParkingSpot
    ParkingService --> ParkingLot
    ParkingService --> ParkingStrategy
    ParkingService ..> PaymentService
    PaymentService --> PricingStrategy
```

---

## 4. Design Patterns & SOLID Principles

| Pattern / Principle | Where Used | Purpose |
| :--- | :--- | :--- |
| **Singleton** | `ParkingLot` | Single shared source of truth for floors, spots, active tickets, and revenue using thread-safe double-checked locking. |
| **Factory** | `VehicleFactory` | Centralizes creation of `Bike`, `Car`, and `Truck` instances from `VehicleType`. |
| **Strategy** | `ParkingStrategy`, `PricingStrategy` | Allows runtime swapping of spot selection (`BestFitSpotStrategy`, `FirstAvailableSpotStrategy`) and billing (`VehicleTypePricingStrategy`, `HourlyPricingStrategy`). |
| **Single Responsibility (SRP)** | `ParkingService`, `PaymentService`, `ParkingLot` | Separates orchestration (`ParkingService`), billing/transactions (`PaymentService`), and state storage (`ParkingLot`). |
| **Open/Closed (OCP)** | `ParkingStrategy`, `PricingStrategy` | New allocation or pricing rules can be added as new classes without modifying existing services. |

---

## 5. Compatibility & Default Pricing Matrix

| Vehicle Type | Size Rank | Compatible Spots | Default Hourly Rate |
| :--- | :---: | :--- | :---: |
| `BIKE` | 1 | `BIKE_SPOT`, `COMPACT_SPOT`, `LARGE_SPOT` | Rs. 20 / hr |
| `CAR` | 2 | `COMPACT_SPOT`, `LARGE_SPOT` | Rs. 50 / hr |
| `TRUCK` | 3 | `LARGE_SPOT` | Rs. 100 / hr |

> Minimum billing duration is **1 hour** (partial hours are rounded up via `Math.ceil(minutes / 60.0)`).

---

## 6. How to Compile and Run

From inside `DAY07/parkinglot`:

```bash
javac -d out Main.java enums/*.java factory/*.java model/*.java service/*.java strategy/*.java
java -cp out Main
```

On Windows PowerShell:

```powershell
Set-Location DAY07/parkinglot
$files = Get-ChildItem -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac -d out $files
java -cp out Main
```
