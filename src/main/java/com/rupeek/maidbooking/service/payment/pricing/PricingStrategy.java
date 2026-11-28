package com.rupeek.maidbooking.service.payment.pricing;

import com.rupeek.maidbooking.domain.model.Maid;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PricingStrategy {
    BigDecimal priceFor(Maid maid, LocalDateTime occurrence);
}
