package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.BookingRepository;
import com.rupeek.maidbooking.dao.MaidRepository;
import com.rupeek.maidbooking.domain.enums.BookingType;
import com.rupeek.maidbooking.domain.model.*;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingService {
    private final MaidRepository maids;
    private final BookingRepository bookings;

    public BookingService(MaidRepository maids, BookingRepository bookings) { this.maids = maids; this.bookings = bookings; }

    public Booking book(String customerName, String maidId, String maidName, BookingType type,
                        List<LocalDateTime> occurrences) {
        if (customerName == null || customerName.isBlank()) throw new IllegalArgumentException("Customer name is required");
        if (type == null) throw new IllegalArgumentException("Booking type is required");
        if (occurrences == null || occurrences.isEmpty()) throw new IllegalArgumentException("At least one occurrence is required");
        if (occurrences.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Booking occurrences cannot be null");
        }
        List<LocalDateTime> sortedOccurrences = occurrences.stream().sorted().toList();
        LocalDateTime previousEnd = null;
        for (LocalDateTime start : sortedOccurrences) {
            if (type != BookingType.INSTANT && start.isBefore(LocalDateTime.now())) {
                throw new IllegalArgumentException("Booking occurrences must be in the future");
            }
            if (previousEnd != null && start.isBefore(previousEnd)) {
                throw new IllegalArgumentException("Booking occurrences cannot overlap");
            }
            previousEnd = start.plusHours(1);
        }

        boolean automaticAssignment = (maidId == null || maidId.isBlank())
            && (maidName == null || maidName.isBlank());
        List<Maid> candidates = resolveMaids(maidId, maidName);
        for (Maid maid : candidates) {
            if (sortedOccurrences.stream().anyMatch(start -> !maid.isAvailable(start, start.plusHours(1)))) {
                if (automaticAssignment) continue;
                throw new IllegalStateException("Maid is outside availability for one or more requested occurrences");
            }
            Booking booking = new Booking(UUID.randomUUID().toString(), customerName, maid.id(), maid.name(),
                type, sortedOccurrences);
            if (bookings.trySaveIfAvailable(booking)) return booking;
            if (!automaticAssignment) {
                throw new IllegalStateException("Maid already booked for one or more requested occurrences");
            }
        }
        throw new IllegalStateException("No maid is available for the requested occurrences");
    }

    private List<Maid> resolveMaids(String maidId, String maidName) {
        boolean hasMaidId = maidId != null && !maidId.isBlank();
        boolean hasMaidName = maidName != null && !maidName.isBlank();
        if (maidId != null && !hasMaidId) throw new IllegalArgumentException("Maid ID cannot be blank");
        if (maidName != null && !hasMaidName) throw new IllegalArgumentException("Maid name cannot be blank");
        if (!hasMaidId && !hasMaidName) {
            return maids.findAll();
        }

        Maid maidById = hasMaidId
            ? maids.findById(maidId).orElseThrow(() -> new NoSuchElementException("Maid not found: " + maidId))
            : null;
        Maid maidByName = null;
        if (hasMaidName) {
            List<Maid> matchingMaids = maids.findAll().stream()
                .filter(maid -> maid.name().equals(maidName))
                .toList();
            if (matchingMaids.isEmpty()) throw new NoSuchElementException("Maid not found: " + maidName);
            if (matchingMaids.size() > 1) {
                throw new IllegalArgumentException("Maid name is not unique: " + maidName);
            }
            maidByName = matchingMaids.getFirst();
        }
        if (maidById != null && maidByName != null && !maidById.id().equals(maidByName.id())) {
            throw new IllegalArgumentException("maidId and maidName must identify the same maid");
        }
        return List.of(maidById != null ? maidById : maidByName);
    }

    public Optional<Booking> find(String id) { return bookings.findById(id); }
}
