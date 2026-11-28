package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.BookingRepository;
import com.rupeek.maidbooking.domain.enums.BookingStatus;
import com.rupeek.maidbooking.domain.model.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CancellationService {
    private final BookingRepository bookings;
    private final PaymentService payments;
    private final CancellationPolicy policy;

    public CancellationService(BookingRepository bookings, PaymentService payments, CancellationPolicy policy) {
        this.bookings = bookings;
        this.payments = payments;
        this.policy = policy;
    }

    public BigDecimal cancel(String bookingId, LocalDateTime occurrence) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NoSuchElementException("Booking not found"));
        if (booking.status() == BookingStatus.CANCELLED) throw new IllegalStateException("Booking already cancelled");
        List<LocalDateTime> occurrences = occurrence == null
            ? booking.occurrences()
            : List.of(occurrence);
        if (occurrences.stream().anyMatch(slot -> !booking.occurrences().contains(slot))) {
            throw new IllegalArgumentException("Occurrence is not part of this booking");
        }

        BigDecimal refund = BigDecimal.ZERO.setScale(2);
        LocalDateTime now = LocalDateTime.now();
        for (LocalDateTime slot : occurrences) {
            refund = refund.add(payments.refund(bookingId, slot, policy.refundPercentage(slot, now)));
        }

        bookings.updateBooking(bookingId, current -> {
            if (current.status() == BookingStatus.CANCELLED) {
                throw new IllegalStateException("Booking already cancelled");
            }
            if (occurrence == null) current.cancelAll();
            else current.cancelOccurrence(occurrence);
        });
        return refund;
    }
}
