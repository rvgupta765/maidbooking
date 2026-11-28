package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.domain.enums.BookingType;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class InstantBookingStrategy implements BookingTypeStrategy {
    public BookingType type() {
        return BookingType.INSTANT;
    }

    public List<LocalDateTime> resolveOccurrences(List<LocalDateTime> requestedOccurrences) {
        return List.of(LocalDateTime.now());
    }
}
