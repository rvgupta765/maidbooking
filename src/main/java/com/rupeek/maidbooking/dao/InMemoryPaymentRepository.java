package com.rupeek.maidbooking.dao;

import com.rupeek.maidbooking.domain.model.Payment;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryPaymentRepository implements PaymentRepository {
    private final Map<PaymentKey, Payment> payments = new ConcurrentHashMap<>();
    private final Map<String, PaymentKey> idempotencyKeys = new ConcurrentHashMap<>();

    public synchronized Payment save(Payment payment, String idempotencyKey) {
        PaymentKey paymentKey = new PaymentKey(payment.bookingId(), payment.occurrence());
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            PaymentKey existingKey = idempotencyKeys.get(idempotencyKey);
            if (existingKey != null && !existingKey.equals(paymentKey)) {
                throw new IllegalArgumentException("Idempotency key is already associated with another payment");
            }
            idempotencyKeys.put(idempotencyKey, paymentKey);
        }
        payments.put(paymentKey, payment);
        return payment;
    }

    public Optional<Payment> findByBookingAndOccurrence(String bookingId, LocalDateTime occurrence) {
        return Optional.ofNullable(payments.get(new PaymentKey(bookingId, occurrence)));
    }

    public List<Payment> findByBookingId(String bookingId) {
        return payments.values().stream()
            .filter(payment -> payment.bookingId().equals(bookingId))
            .sorted(Comparator.comparing(Payment::occurrence))
            .toList();
    }

    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        PaymentKey paymentKey = idempotencyKeys.get(idempotencyKey);
        return paymentKey == null ? Optional.empty() : Optional.ofNullable(payments.get(paymentKey));
    }

    private record PaymentKey(String bookingId, LocalDateTime occurrence) {}
}
