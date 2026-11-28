package com.rupeek.maidbooking.service.payment.gateway;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class UpiPaymentProcessor implements PaymentMethodProcessor {
    private final PaymentGateway gateway;

    public UpiPaymentProcessor(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public String method() {
        return "UPI";
    }

    public String charge(String bookingId, BigDecimal amount) {
        return gateway.charge(bookingId, method(), amount);
    }
}
