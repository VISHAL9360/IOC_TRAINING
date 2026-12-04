package com.moviebooking.lld.service;

import com.moviebooking.lld.model.SeatLock;
import com.moviebooking.lld.model.Show;
import com.moviebooking.lld.model.ShowSeat;

import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe seat lock manager preventing double-booking across concurrent users.
 * Supports atomic all-or-nothing multi-seat lock acquisition and TTL expiration.
 */
public class SeatLockService {

    private final long lockTtlSeconds;
    private final Clock clock;
    private final Map<String, Map<String, SeatLock>> locksByShow = new ConcurrentHashMap<>();

    public SeatLockService(long lockTtlSeconds) {
        this(lockTtlSeconds, Clock.systemUTC());
    }

    public SeatLockService(long lockTtlSeconds, Clock clock) {
        if (lockTtlSeconds <= 0) throw new IllegalArgumentException("Lock TTL must be positive");
        this.lockTtlSeconds = lockTtlSeconds;
        this.clock = clock;
    }

    public synchronized List<ShowSeat> lockSeats(Show show, List<String> seatIds, String userId) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("At least one seat must be selected");
        }
        releaseExpiredLocks(show);

        List<String> sortedUniqueIds = seatIds.stream()
                .map(String::toUpperCase)
                .distinct()
                .sorted()
                .toList();

        List<ShowSeat> lockedSeats = new ArrayList<>();
        Map<String, SeatLock> showLocks = locksByShow.computeIfAbsent(show.getShowId(), k -> new ConcurrentHashMap<>());
        Instant now = clock.instant();

        for (String seatId : sortedUniqueIds) {
            ShowSeat showSeat = show.getShowSeat(seatId);
            if (!showSeat.tryLock()) {
                // Roll back any seats already locked in this batch
                rollbackBatch(show, lockedSeats, showLocks);
                throw new IllegalStateException("Seat " + seatId + " is not available (status: " + showSeat.getStatus() + ")");
            }
            lockedSeats.add(showSeat);
        }

        for (ShowSeat ss : lockedSeats) {
            String sid = ss.getSeat().getSeatId();
            showLocks.put(sid, new SeatLock(show.getShowId(), sid, userId, now, lockTtlSeconds));
        }

        return lockedSeats;
    }

    public synchronized boolean validateLockOwnedBy(Show show, List<ShowSeat> seats, String userId) {
        Instant now = clock.instant();
        Map<String, SeatLock> showLocks = locksByShow.getOrDefault(show.getShowId(), Map.of());
        for (ShowSeat ss : seats) {
            SeatLock lock = showLocks.get(ss.getSeat().getSeatId());
            if (lock == null || !lock.getLockedByUserId().equals(userId) || lock.isExpired(now)) {
                return false;
            }
        }
        return true;
    }

    public synchronized void unlockSeats(Show show, List<ShowSeat> seats, String userId) {
        Map<String, SeatLock> showLocks = locksByShow.getOrDefault(show.getShowId(), new ConcurrentHashMap<>());
        for (ShowSeat ss : seats) {
            String sid = ss.getSeat().getSeatId();
            SeatLock lock = showLocks.get(sid);
            if (lock != null && lock.getLockedByUserId().equals(userId)) {
                showLocks.remove(sid);
                ss.releaseLock();
            }
        }
    }

    public synchronized void clearLocksOnConfirm(Show show, List<ShowSeat> seats) {
        Map<String, SeatLock> showLocks = locksByShow.getOrDefault(show.getShowId(), new ConcurrentHashMap<>());
        for (ShowSeat ss : seats) {
            showLocks.remove(ss.getSeat().getSeatId());
        }
    }

    public synchronized int releaseExpiredLocks(Show show) {
        Instant now = clock.instant();
        Map<String, SeatLock> showLocks = locksByShow.get(show.getShowId());
        if (showLocks == null || showLocks.isEmpty()) return 0;

        int released = 0;
        Iterator<Map.Entry<String, SeatLock>> it = showLocks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, SeatLock> entry = it.next();
            if (entry.getValue().isExpired(now)) {
                show.getShowSeat(entry.getKey()).releaseLock();
                it.remove();
                released++;
            }
        }
        return released;
    }

    private void rollbackBatch(Show show, List<ShowSeat> acquired, Map<String, SeatLock> showLocks) {
        for (ShowSeat ss : acquired) {
            ss.releaseLock();
            showLocks.remove(ss.getSeat().getSeatId());
        }
    }
}
