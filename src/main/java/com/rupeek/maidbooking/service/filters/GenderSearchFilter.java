package com.rupeek.maidbooking.service.filters;

import com.rupeek.maidbooking.domain.model.Maid;
import org.springframework.stereotype.Component;

@Component
public class GenderSearchFilter implements MaidSearchFilter {
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        return criteria.gender() == null || maid.gender() == criteria.gender();
    }
}
