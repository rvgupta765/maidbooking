package com.rupeek.maidbooking.service.payment.pricing;

import com.rupeek.maidbooking.domain.model.Maid;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class ListedPriceStrategy implements PricingStrategy {
    public BigDecimal priceFor(Maid maid, LocalDateTime occurrence) {
        return maid.price();
    }
}
