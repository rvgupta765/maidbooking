package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.BookingRepository;
import com.rupeek.maidbooking.dao.MaidRepository;
import com.rupeek.maidbooking.domain.enums.Gender;
import com.rupeek.maidbooking.domain.model.*;
import com.rupeek.maidbooking.service.filters.MaidSearchCriteria;
import com.rupeek.maidbooking.service.filters.MaidSearchFilter;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class MaidService {
    private final MaidRepository maids;
    private final BookingRepository bookings;
    private final List<MaidSearchFilter> searchFilters;

    public MaidService(MaidRepository maids, BookingRepository bookings, List<MaidSearchFilter> searchFilters) {
        this.maids = maids;
        this.bookings = bookings;
        this.searchFilters = List.copyOf(searchFilters);
    }

    public Maid add(String name, String locality, Set<String> skills, BigDecimal price, Gender gender,
                    double rating, List<AvailabilityWindow> availability) {
        Maid maid = new Maid("maid-" + UUID.randomUUID(), name, locality, skills, price, gender, rating, availability);
        return maids.saveNew(maid);
    }

    public List<Maid> discover(String locality, String skill, LocalDateTime start, LocalDateTime end,
                               Double minRating, BigDecimal maxPrice, Gender gender) {
        if (start == null || end == null || end.isBefore(start) || end.isEqual(start))
            throw new IllegalArgumentException("A valid start and end time is required");
        if (minRating != null && (!Double.isFinite(minRating) || minRating < 0 || minRating > 5)) {
            throw new IllegalArgumentException("Minimum rating must be between 0 and 5");
        }
        if (maxPrice != null && maxPrice.signum() <= 0) {
            throw new IllegalArgumentException("Maximum price must be positive");
        }
        List<Maid> allMaids = maids.findAll();
        Set<String> unavailableMaidIds = bookings.findUnavailableMaidIds(
            allMaids.stream().map(Maid::id).toList(), start, end);
        MaidSearchCriteria criteria = new MaidSearchCriteria(
            locality, skill, start, end, minRating, maxPrice, gender, unavailableMaidIds);
        return allMaids.stream()
            .filter(maid -> searchFilters.stream().allMatch(filter -> filter.matches(maid, criteria)))
            .toList();
    }
}
