package com.rupeek.maidbooking.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public record Payment(String id, String bookingId, String method, BigDecimal amount, BigDecimal refundedAmount,
                      LocalDateTime occurrence, PaymentStatus status) {
    public Payment {
        if (id == null || id.isBlank() || bookingId == null || bookingId.isBlank()
            || method == null || method.isBlank() || occurrence == null || amount == null
            || amount.signum() <= 0 || refundedAmount == null
            || refundedAmount.signum() < 0 || refundedAmount.compareTo(amount) > 0) {
            throw new IllegalArgumentException("Payment amounts are invalid");
        }
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        refundedAmount = refundedAmount.setScale(2, RoundingMode.UNNECESSARY);
        if (status == null
            || (status == PaymentStatus.PAID && refundedAmount.signum() != 0)
            || (status == PaymentStatus.PARTIALLY_REFUNDED
                && (refundedAmount.signum() == 0 || refundedAmount.compareTo(amount) >= 0))
            || (status == PaymentStatus.REFUNDED && refundedAmount.compareTo(amount) != 0)) {
            throw new IllegalArgumentException("Payment status does not match refunded amount");
        }
    }

    public enum PaymentStatus { PAID, PARTIALLY_REFUNDED, REFUNDED }
}
