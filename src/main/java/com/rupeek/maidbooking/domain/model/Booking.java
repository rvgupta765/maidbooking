package com.rupeek.maidbooking.domain.model;

import com.rupeek.maidbooking.domain.enums.BookingStatus;
import com.rupeek.maidbooking.domain.enums.BookingType;
import java.time.LocalDateTime;
import java.util.*;

public class Booking {
    private final String id;
    private final String customerId;
    private final String customerName;
    private final String maidId;
    private final String maidName;
    private final BookingType type;
    private final List<LocalDateTime> occurrences;
    private BookingStatus status = BookingStatus.CONFIRMED;

    public Booking(String id, String customerName, String maidId, String maidName, BookingType type,
                   List<LocalDateTime> occurrences) {
        if (occurrences == null || occurrences.isEmpty()) throw new IllegalArgumentException("At least one occurrence is required");
        this.id = id;
        if (customerName == null || customerName.isBlank()) throw new IllegalArgumentException("Customer name is required");
        this.customerId = UUID.randomUUID().toString();
        this.customerName = customerName;
        this.maidId = maidId;
        this.maidName = maidName;
        this.type = type;
        this.occurrences = new ArrayList<>(occurrences);
    }

    public synchronized boolean overlaps(String maidId, LocalDateTime start, LocalDateTime end) {
        if (!this.maidId.equals(maidId) || status == BookingStatus.CANCELLED) return false;
        for (LocalDateTime occurrence : occurrences) {
            LocalDateTime bookedEnd = occurrence.plusHours(1);
            if (occurrence.isBefore(end) && start.isBefore(bookedEnd)) return true;
        }
        return false;
    }

    public synchronized void cancelOccurrence(LocalDateTime occurrence) {
        if (!occurrences.remove(occurrence)) throw new IllegalArgumentException("Occurrence not found");
        if (occurrences.isEmpty()) status = BookingStatus.CANCELLED;
    }

    public synchronized void cancelAll() { status = BookingStatus.CANCELLED; occurrences.clear(); }
    public String id() { return id; }
    public String customerId() { return customerId; }
    public String customerName() { return customerName; }
    public String maidId() { return maidId; }
    public String maidName() { return maidName; }
    public BookingType type() { return type; }
    public synchronized BookingStatus status() { return status; }
    public synchronized List<LocalDateTime> occurrences() { return List.copyOf(occurrences); }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getMaidId() { return maidId; }
    public String getMaidName() { return maidName; }
    public BookingType getType() { return type; }
    public synchronized BookingStatus getStatus() { return status; }
    public synchronized List<LocalDateTime> getOccurrences() { return List.copyOf(occurrences); }
}
