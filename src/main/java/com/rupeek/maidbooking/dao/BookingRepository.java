package com.rupeek.maidbooking.dao;

import com.rupeek.maidbooking.domain.model.Booking;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;

public interface BookingRepository {
    Booking save(Booking booking);
    boolean trySaveIfAvailable(Booking booking);
    Optional<Booking> findById(String id);
    List<Booking> findAll();
    boolean isAvailable(String maidId, LocalDateTime start, LocalDateTime end);
    Set<String> findUnavailableMaidIds(Collection<String> maidIds, LocalDateTime start, LocalDateTime end);
    Booking updateBooking(String id, Consumer<Booking> update);
}
