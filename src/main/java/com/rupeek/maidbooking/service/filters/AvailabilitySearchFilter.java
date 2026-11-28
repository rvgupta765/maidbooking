package com.rupeek.maidbooking.service.filters;

import com.rupeek.maidbooking.domain.model.Maid;
import org.springframework.stereotype.Component;

@Component
public class AvailabilitySearchFilter implements MaidSearchFilter {
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        return maid.isAvailable(criteria.start(), criteria.end())
            && !criteria.unavailableMaidIds().contains(maid.id());
    }
}
