package com.moviebooking.lld.model;

import java.time.Instant;

public class SeatLock {
    private final String showId;
    private final String seatId;
    private final String lockedByUserId;
    private final Instant lockedAt;
    private final Instant expiresAt;

    public SeatLock(String showId, String seatId, String lockedByUserId, Instant lockedAt, long ttlSeconds) {
        this.showId = showId;
        this.seatId = seatId;
        this.lockedByUserId = lockedByUserId;
        this.lockedAt = lockedAt;
        this.expiresAt = lockedAt.plusSeconds(ttlSeconds);
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public String getShowId() { return showId; }
    public String getSeatId() { return seatId; }
    public String getLockedByUserId() { return lockedByUserId; }
    public Instant getLockedAt() { return lockedAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
