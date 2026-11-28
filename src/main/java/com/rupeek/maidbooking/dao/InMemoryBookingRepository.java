package com.rupeek.maidbooking.dao;

import com.rupeek.maidbooking.domain.model.Booking;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Repository
public class InMemoryBookingRepository implements BookingRepository {
    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> bookingIdsByMaid = new ConcurrentHashMap<>();
    private final Map<String, Object> locksByMaid = new ConcurrentHashMap<>();

    public Booking save(Booking booking) {
        synchronized (lockFor(booking.maidId())) {
            Booking existing = bookings.get(booking.id());
            if (existing != null && !existing.maidId().equals(booking.maidId())) {
                throw new IllegalArgumentException("A booking cannot be reassigned to another maid");
            }
            bookings.put(booking.id(), booking);
            bookingIdsByMaid.computeIfAbsent(booking.maidId(), ignored -> ConcurrentHashMap.newKeySet())
                .add(booking.id());
            return booking;
        }
    }

    public boolean trySaveIfAvailable(Booking booking) {
        synchronized (lockFor(booking.maidId())) {
            if (booking.occurrences().stream().anyMatch(occurrence ->
                !isAvailableForMaid(booking.maidId(), occurrence, occurrence.plusHours(1)))) {
                return false;
            }
            bookings.put(booking.id(), booking);
            bookingIdsByMaid.computeIfAbsent(booking.maidId(), ignored -> ConcurrentHashMap.newKeySet())
                .add(booking.id());
            return true;
        }
    }

    public Optional<Booking> findById(String id) { return Optional.ofNullable(bookings.get(id)); }
    public List<Booking> findAll() { return new ArrayList<>(bookings.values()); }

    public boolean isAvailable(String maidId, LocalDateTime start, LocalDateTime end) {
        synchronized (lockFor(maidId)) {
            return isAvailableForMaid(maidId, start, end);
        }
    }

    public Set<String> findUnavailableMaidIds(Collection<String> maidIds, LocalDateTime start, LocalDateTime end) {
        Set<String> unavailable = new HashSet<>();
        for (String maidId : maidIds) {
            synchronized (lockFor(maidId)) {
                if (!isAvailableForMaid(maidId, start, end)) unavailable.add(maidId);
            }
        }
        return Set.copyOf(unavailable);
    }

    public Booking updateBooking(String id, Consumer<Booking> update) {
        Booking existing = bookings.get(id);
        if (existing == null) throw new NoSuchElementException("Booking not found: " + id);
        synchronized (lockFor(existing.maidId())) {
            Booking current = bookings.get(id);
            if (current == null) throw new NoSuchElementException("Booking not found: " + id);
            update.accept(current);
            return current;
        }
    }

    private boolean isAvailableForMaid(String maidId, LocalDateTime start, LocalDateTime end) {
        Set<String> bookingIds = bookingIdsByMaid.getOrDefault(maidId, Set.of());
        for (String bookingId : bookingIds) {
            Booking booking = bookings.get(bookingId);
            if (booking != null && booking.overlaps(maidId, start, end)) return false;
        }
        return true;
    }

    private Object lockFor(String maidId) {
        return locksByMaid.computeIfAbsent(maidId, ignored -> new Object());
    }
}
