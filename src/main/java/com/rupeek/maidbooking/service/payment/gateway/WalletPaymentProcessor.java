package com.rupeek.maidbooking.service.payment.gateway;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class WalletPaymentProcessor implements PaymentMethodProcessor {
    private final PaymentGateway gateway;

    public WalletPaymentProcessor(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public String method() {
        return "WALLET";
    }

    public String charge(String bookingId, BigDecimal amount) {
        return gateway.charge(bookingId, method(), amount);
    }
}
