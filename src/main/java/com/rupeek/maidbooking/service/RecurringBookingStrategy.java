package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.domain.enums.BookingType;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class RecurringBookingStrategy implements BookingTypeStrategy {
    public BookingType type() {
        return BookingType.RECURRING;
    }

    public List<LocalDateTime> resolveOccurrences(List<LocalDateTime> requestedOccurrences) {
        if (requestedOccurrences == null || requestedOccurrences.isEmpty()) {
            throw new IllegalArgumentException("Recurring booking requires at least one occurrence");
        }
        return List.copyOf(requestedOccurrences);
    }
}
