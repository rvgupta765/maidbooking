package com.rupeek.maidbooking.domain.model;

import com.rupeek.maidbooking.domain.enums.Gender;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public record Maid(String id, String name, String locality, Set<String> skills, BigDecimal price,
                   Gender gender, double rating, List<AvailabilityWindow> availability) {
    public Maid {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Maid ID is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Maid name is required");
        if (locality == null || locality.isBlank()) throw new IllegalArgumentException("Maid locality is required");
        if (skills == null || skills.isEmpty() || skills.stream().anyMatch(skill -> skill == null || skill.isBlank())) {
            throw new IllegalArgumentException("At least one valid skill is required");
        }
        if (price == null || price.signum() <= 0 || price.scale() > 2) {
            throw new IllegalArgumentException("Price must be positive with at most two decimal places");
        }
        price = price.setScale(2, RoundingMode.UNNECESSARY);
        if (gender == null) throw new IllegalArgumentException("Gender is required");
        if (!Double.isFinite(rating) || rating < 0 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 0 and 5");
        }
        if (availability == null || availability.isEmpty() || availability.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("At least one valid availability window is required");
        }
        skills = Set.copyOf(skills);
        availability = List.copyOf(availability);
    }

    public boolean isAvailable(LocalDateTime start, LocalDateTime end) {
        return availability.stream().anyMatch(window -> !start.isBefore(window.start()) && !end.isAfter(window.end()));
    }
}
