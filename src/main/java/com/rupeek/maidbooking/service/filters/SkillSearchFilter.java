package com.rupeek.maidbooking.service.filters;

import com.rupeek.maidbooking.domain.model.Maid;
import org.springframework.stereotype.Component;

@Component
public class SkillSearchFilter implements MaidSearchFilter {
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        return criteria.skill() == null
            || maid.skills().stream().anyMatch(skill -> skill.equalsIgnoreCase(criteria.skill()));
    }
}
