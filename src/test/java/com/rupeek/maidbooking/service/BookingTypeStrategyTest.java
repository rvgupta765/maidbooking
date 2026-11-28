package com.rupeek.maidbooking.service;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BookingTypeStrategyTest {
    @Test
    void scheduledBookingRequiresExactlyOneOccurrence() {
        ScheduledBookingStrategy strategy = new ScheduledBookingStrategy();
        LocalDateTime occurrence = LocalDateTime.now().plusDays(1);

        assertEquals(List.of(occurrence), strategy.resolveOccurrences(List.of(occurrence)));
        assertThrows(IllegalArgumentException.class, () -> strategy.resolveOccurrences(List.of()));
        assertThrows(IllegalArgumentException.class,
            () -> strategy.resolveOccurrences(List.of(occurrence, occurrence.plusDays(1))));
    }

    @Test
    void recurringBookingRequiresAtLeastOneOccurrence() {
        RecurringBookingStrategy strategy = new RecurringBookingStrategy();

        assertThrows(IllegalArgumentException.class, () -> strategy.resolveOccurrences(null));
        assertEquals(2, strategy.resolveOccurrences(List.of(
            LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(8))).size());
    }
}
