package com.rupeek.maidbooking.service.filters;

import com.rupeek.maidbooking.domain.model.Maid;

public interface MaidSearchFilter {
    boolean matches(Maid maid, MaidSearchCriteria criteria);
}
