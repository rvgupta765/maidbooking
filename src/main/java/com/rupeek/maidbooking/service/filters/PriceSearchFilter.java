package com.rupeek.maidbooking.service.filters;

import com.rupeek.maidbooking.domain.model.Maid;
import org.springframework.stereotype.Component;

@Component
public class PriceSearchFilter implements MaidSearchFilter {
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        return criteria.maxPrice() == null || maid.price().compareTo(criteria.maxPrice()) <= 0;
    }
}
