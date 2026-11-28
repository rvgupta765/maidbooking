package com.rupeek.maidbooking.service.payment.gateway;

import java.math.BigDecimal;

public interface PaymentMethodProcessor {
    String method();
    String charge(String bookingId, BigDecimal amount);
}
