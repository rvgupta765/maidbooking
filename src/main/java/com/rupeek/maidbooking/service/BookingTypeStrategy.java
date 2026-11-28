package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.domain.enums.BookingType;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingTypeStrategy {
    BookingType type();
    List<LocalDateTime> resolveOccurrences(List<LocalDateTime> requestedOccurrences);
}
