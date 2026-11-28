package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.*;
import com.rupeek.maidbooking.domain.enums.*;
import com.rupeek.maidbooking.domain.model.*;
import com.rupeek.maidbooking.exception.MaidAlreadyExistsException;
import com.rupeek.maidbooking.service.filters.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MaidServiceTest {
    private MaidRepository maids;
    private BookingRepository bookings;
    private MaidService service;
    private LocalDateTime start;

    @BeforeEach
    void setup() {
        maids = new InMemoryMaidRepository();
        bookings = new InMemoryBookingRepository();
        start = LocalDateTime.now().plusDays(1).withMinute(0).withSecond(0).withNano(0);
        maids.save(new Maid("m1", "Asha", "Indiranagar", Set.of("cleaning"), new BigDecimal("500"),
            Gender.FEMALE, 4.8, List.of(new AvailabilityWindow(start.minusHours(1), start.plusHours(2)))));
        service = new MaidService(maids, bookings, List.of(
            new LocalitySearchFilter(), new SkillSearchFilter(), new RatingSearchFilter(),
            new PriceSearchFilter(), new GenderSearchFilter(), new AvailabilitySearchFilter()));
    }

    @Test
    void appliesAllFiltersAndOnlyReturnsActuallyAvailableMaids() {
        assertEquals(1, service.discover("indiranagar", "CLEANING", start, start.plusHours(1),
            4.5, new BigDecimal("600"), Gender.FEMALE).size());

        bookings.save(new Booking("b1", "c1", "m1", "Asha", BookingType.SCHEDULED, List.of(start)));

        assertTrue(service.discover(null, null, start, start.plusHours(1),
            null, null, null).isEmpty());
    }

    @Test
    void availabilityLookupOnlyMarksMaidWithOverlappingBookingUnavailable() {
        bookings.save(new Booking("b1", "c1", "m1", "Asha", BookingType.SCHEDULED, List.of(start)));
        Maid other = new Maid("m2", "Bina", "Elsewhere", Set.of("cooking"), new BigDecimal("600"),
            Gender.FEMALE, 4.5, List.of(new AvailabilityWindow(start.minusHours(1), start.plusHours(2))));
        maids.save(other);

        assertEquals(Set.of("m1"), bookings.findUnavailableMaidIds(
            List.of("m1", "m2"), start, start.plusHours(1)));
    }

    @Test
    void repositoryRejectsDuplicateMaidIdWithoutReplacingExistingProfile() {
        Maid duplicate = new Maid("m1", "Different Profile", "Elsewhere", Set.of("cooking"),
            new BigDecimal("700"), Gender.OTHER, 4.0, List.of(new AvailabilityWindow(start, start.plusHours(2))));

        assertThrows(MaidAlreadyExistsException.class, () -> maids.saveNew(duplicate));
        assertEquals("Asha", maids.findById("m1").orElseThrow().name());
    }
}
