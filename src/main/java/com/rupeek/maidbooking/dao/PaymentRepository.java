package com.rupeek.maidbooking.dao;

import com.rupeek.maidbooking.domain.model.Payment;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository {
    Payment save(Payment payment, String idempotencyKey);
    Optional<Payment> findByBookingAndOccurrence(String bookingId, LocalDateTime occurrence);
    List<Payment> findByBookingId(String bookingId);
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
}
