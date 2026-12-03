package enums;

/**
 * Physical parking spot sizes. A spot can accommodate any vehicle whose
 * size rank is less than or equal to the spot's capacity rank.
 */
public enum SpotType {
    BIKE_SPOT(1),
    COMPACT_SPOT(2),
    LARGE_SPOT(3);

    private final int capacityRank;

    SpotType(int capacityRank) {
        this.capacityRank = capacityRank;
    }

    public int getCapacityRank() {
        return capacityRank;
    }

    public boolean canAccommodate(VehicleType vehicleType) {
        return vehicleType != null && this.capacityRank >= vehicleType.getSizeRank();
    }
}
