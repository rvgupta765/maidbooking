package com.rupeek.maidbooking.service.payment.gateway;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.UUID;

@Component
public class MockPaymentGateway implements PaymentGateway {
    public String charge(String bookingId, String method, BigDecimal amount) {
        if (amount == null || amount.signum() < 0) throw new IllegalArgumentException("Payment amount cannot be negative");
        return "pay_" + UUID.randomUUID();
    }

    public String refund(String paymentId, BigDecimal amount) {
        if (amount == null || amount.signum() < 0) throw new IllegalArgumentException("Refund amount cannot be negative");
        return "refund_" + UUID.randomUUID();
    }
}
