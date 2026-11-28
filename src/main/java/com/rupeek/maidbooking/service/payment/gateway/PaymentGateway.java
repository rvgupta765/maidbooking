package com.rupeek.maidbooking.service.payment.gateway;

import java.math.BigDecimal;

public interface PaymentGateway {
    String charge(String bookingId, String method, BigDecimal amount);
    String refund(String paymentId, BigDecimal amount);
}
