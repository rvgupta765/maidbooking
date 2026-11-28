package com.rupeek.maidbooking.service.filters;

import com.rupeek.maidbooking.domain.enums.Gender;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record MaidSearchCriteria(String locality, String skill, LocalDateTime start, LocalDateTime end,
                                 Double minRating, BigDecimal maxPrice, Gender gender,
                                 Set<String> unavailableMaidIds) {
    public MaidSearchCriteria {
        unavailableMaidIds = Set.copyOf(unavailableMaidIds);
    }
}
