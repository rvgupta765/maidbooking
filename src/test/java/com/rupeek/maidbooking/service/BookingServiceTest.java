package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.*;
import com.rupeek.maidbooking.domain.enums.*;
import com.rupeek.maidbooking.domain.model.*;
import org.junit.jupiter.api.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingServiceTest {
    private MaidRepository maids;
    private BookingRepository bookings;
    private BookingService service;
    private final LocalDateTime start = LocalDateTime.now().plusDays(1).withMinute(0).withSecond(0).withNano(0);

    @BeforeEach
    void setup() {
        maids = new InMemoryMaidRepository();
        bookings = new InMemoryBookingRepository();
        service = new BookingService(maids, bookings);
        maids.save(new Maid("m1", "Asha", "Indiranagar", Set.of("cleaning"), new BigDecimal("500"),
            Gender.FEMALE, 4.8, List.of(new AvailabilityWindow(start.minusHours(1), start.plusDays(8)))));
    }

    @Test
    void preventsOverlappingBookings() {
        service.book("c1", "m1", null, BookingType.SCHEDULED, List.of(start));
        assertThrows(IllegalStateException.class,
            () -> service.book("c2", "m1", null, BookingType.SCHEDULED, List.of(start.plusMinutes(30))));
    }

    @Test
    void booksAnyMaidAvailableForEveryRequestedOccurrenceWhenNoMaidIsSpecified() {
        Booking booking = service.book("Anita Sharma", null, null, BookingType.SCHEDULED, List.of(start));

        assertEquals("m1", booking.maidId());
    }

    @Test
    void recurringReservationIsAtomicWhenOneOccurrenceIsBusy() {
        LocalDateTime busySlot = start.plusDays(2);
        bookings.save(new Booking("existing", "c0", "m1", "Asha", BookingType.SCHEDULED, List.of(busySlot)));

        assertThrows(IllegalStateException.class,
            () -> service.book("c1", "m1", null, BookingType.RECURRING, List.of(start, busySlot)));
        assertTrue(bookings.isAvailable("m1", start, start.plusHours(1)));
        assertFalse(bookings.isAvailable("m1", busySlot, busySlot.plusHours(1)));
    }

    @Test
    void rejectsOverlappingOccurrencesInOneRecurringRequest() {
        assertThrows(IllegalArgumentException.class,
            () -> service.book("c1", "m1", null, BookingType.RECURRING, List.of(start, start.plusMinutes(30))));
    }

    @Test
    void instantBookingCanReserveTheCurrentTime() {
        LocalDateTime now = LocalDateTime.now();
        maids.save(new Maid("instant-maid", "Bina", "Indiranagar", Set.of("cleaning"), new BigDecimal("500"),
            Gender.FEMALE, 4.7, List.of(new AvailabilityWindow(now.minusHours(1), now.plusHours(2)))));

        Booking booking = service.book("c1", "instant-maid", null, BookingType.INSTANT, List.of(now));

        assertEquals(BookingType.INSTANT, booking.type());
        assertEquals(now, booking.occurrences().getFirst());
    }

    @Test
    void simultaneousBookingsCannotReserveTheSameSlot() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startTogether = new CountDownLatch(1);
        try {
            List<Callable<Boolean>> attempts = List.of(
                bookingAttempt("c1", ready, startTogether),
                bookingAttempt("c2", ready, startTogether));
            List<Future<Boolean>> results = attempts.stream().map(executor::submit).toList();
            assertTrue(ready.await(2, TimeUnit.SECONDS));
            startTogether.countDown();

            long successfulBookings = 0;
            for (Future<Boolean> result : results) {
                if (result.get(2, TimeUnit.SECONDS)) successfulBookings++;
            }
            assertEquals(1, successfulBookings);
        } finally {
            startTogether.countDown();
            executor.shutdownNow();
        }
    }

    private Callable<Boolean> bookingAttempt(String customerId, CountDownLatch ready, CountDownLatch startTogether) {
        return () -> {
            ready.countDown();
            if (!startTogether.await(2, TimeUnit.SECONDS)) throw new IllegalStateException("Timed out waiting to start");
            try {
                service.book(customerId, "m1", null, BookingType.SCHEDULED, List.of(start));
                return true;
            } catch (IllegalStateException alreadyBooked) {
                return false;
            }
        };
    }

    @Test
    void recurringBookingCanCancelOneOccurrence() {
        LocalDateTime second = start.plusDays(7);
        Booking booking = service.book("c1", "m1", null, BookingType.RECURRING, List.of(start, second));
        booking.cancelOccurrence(start);
        assertTrue(booking.occurrences().contains(second));
    }
}
