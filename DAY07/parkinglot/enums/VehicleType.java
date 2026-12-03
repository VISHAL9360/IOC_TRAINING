package enums;

/**
 * Vehicle categories supported by the parking lot, ordered by size rank
 * and paired with their default hourly parking rates (in INR).
 */
public enum VehicleType {
    BIKE(1, 20.0),
    CAR(2, 50.0),
    TRUCK(3, 100.0);

    private final int sizeRank;
    private final double defaultHourlyRate;

    VehicleType(int sizeRank, double defaultHourlyRate) {
        this.sizeRank = sizeRank;
        this.defaultHourlyRate = defaultHourlyRate;
    }

    public int getSizeRank() {
        return sizeRank;
    }

    public double getDefaultHourlyRate() {
        return defaultHourlyRate;
    }
}
