package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.domain.enums.BookingType;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class ScheduledBookingStrategy implements BookingTypeStrategy {
    public BookingType type() {
        return BookingType.SCHEDULED;
    }

    public List<LocalDateTime> resolveOccurrences(List<LocalDateTime> requestedOccurrences) {
        if (requestedOccurrences == null || requestedOccurrences.size() != 1) {
            throw new IllegalArgumentException("Scheduled booking requires exactly one occurrence");
        }
        return List.copyOf(requestedOccurrences);
    }
}
