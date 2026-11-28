package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.*;
import com.rupeek.maidbooking.domain.enums.BookingStatus;
import com.rupeek.maidbooking.domain.enums.BookingType;
import com.rupeek.maidbooking.domain.model.*;
import com.rupeek.maidbooking.service.payment.gateway.*;
import com.rupeek.maidbooking.service.payment.pricing.PricingStrategy;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class PaymentService {
    private final BookingRepository bookings;
    private final MaidRepository maids;
    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final Map<String, PaymentMethodProcessor> paymentMethods;
    private final PricingStrategy pricingStrategy;

    public PaymentService(BookingRepository bookings, MaidRepository maids, PaymentRepository payments,
                         PaymentGateway gateway, List<PaymentMethodProcessor> paymentMethods,
                         PricingStrategy pricingStrategy) {
        this.bookings = bookings;
        this.maids = maids;
        this.payments = payments;
        this.gateway = gateway;
        this.pricingStrategy = pricingStrategy;
        this.paymentMethods = paymentMethods.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
            processor -> processor.method().toUpperCase(Locale.ROOT), processor -> processor));
    }

    public synchronized Payment pay(String bookingId, LocalDateTime requestedOccurrence,
                                    String method, String idempotencyKey) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NoSuchElementException("Booking not found"));
        if (method == null || method.isBlank()) throw new IllegalArgumentException("Payment method is required");
        String normalizedMethod = method.toUpperCase(Locale.ROOT);
        PaymentMethodProcessor processor = paymentMethods.get(normalizedMethod);
        if (processor == null) throw new IllegalArgumentException("Unsupported payment method: " + method);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Payment> keyedPayment = payments.findByIdempotencyKey(idempotencyKey);
            if (keyedPayment.isPresent()) {
                Payment existing = keyedPayment.get();
                if (!existing.bookingId().equals(bookingId) || !existing.method().equals(normalizedMethod)
                    || (requestedOccurrence != null && !existing.occurrence().equals(requestedOccurrence))
                    || (requestedOccurrence == null && booking.type() == BookingType.RECURRING)) {
                    throw new IllegalArgumentException("Idempotency key was already used for a different payment");
                }
                return existing;
            }
        }

        if (booking.status() != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Cancelled bookings cannot be paid");
        }
        LocalDateTime occurrence = resolveOccurrence(booking, requestedOccurrence);

        Optional<Payment> existingPayment = payments.findByBookingAndOccurrence(bookingId, occurrence);
        if (existingPayment.isPresent()) {
            if (!existingPayment.get().method().equals(normalizedMethod)) {
                throw new IllegalStateException("Occurrence has already been paid using a different method");
            }
            return payments.save(existingPayment.get(), idempotencyKey);
        }

        Maid maid = maids.findById(booking.maidId()).orElseThrow(() -> new NoSuchElementException("Maid not found"));
        BigDecimal amount = pricingStrategy.priceFor(maid, occurrence);
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalStateException("Pricing strategy must return a positive amount");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        String gatewayId = processor.charge(bookingId, amount);
        Payment payment = new Payment(gatewayId, bookingId, normalizedMethod, amount, BigDecimal.ZERO, occurrence,
            Payment.PaymentStatus.PAID);
        return payments.save(payment, idempotencyKey);
    }

    public synchronized BigDecimal refund(String bookingId, LocalDateTime occurrence, double percentage) {
        if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("Refund percentage must be between 0 and 100");
        }
        Optional<Payment> maybePayment = payments.findByBookingAndOccurrence(bookingId, occurrence);
        if (maybePayment.isEmpty()) return BigDecimal.ZERO.setScale(2);

        Payment payment = maybePayment.get();
        if (payment.status() == Payment.PaymentStatus.REFUNDED) return BigDecimal.ZERO.setScale(2);
        BigDecimal targetRefund = payment.amount()
            .multiply(BigDecimal.valueOf(percentage))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
            .min(payment.amount());
        BigDecimal refundAmount = targetRefund.subtract(payment.refundedAmount()).max(BigDecimal.ZERO);
        if (refundAmount.signum() == 0) return BigDecimal.ZERO.setScale(2);
        gateway.refund(payment.id(), refundAmount);

        BigDecimal totalRefunded = payment.refundedAmount().add(refundAmount);
        Payment.PaymentStatus status = totalRefunded.compareTo(payment.amount()) == 0
            ? Payment.PaymentStatus.REFUNDED
            : Payment.PaymentStatus.PARTIALLY_REFUNDED;
        payments.save(new Payment(payment.id(), payment.bookingId(), payment.method(), payment.amount(),
            totalRefunded, payment.occurrence(), status), null);
        return refundAmount;
    }

    public List<Payment> findByBookingId(String bookingId) {
        return payments.findByBookingId(bookingId);
    }

    private LocalDateTime resolveOccurrence(Booking booking, LocalDateTime requestedOccurrence) {
        if (requestedOccurrence == null) {
            if (booking.occurrences().size() != 1) {
                throw new IllegalArgumentException("Specify an occurrence when paying for a recurring booking");
            }
            return booking.occurrences().getFirst();
        }
        if (!booking.occurrences().contains(requestedOccurrence)) {
            throw new IllegalArgumentException("Occurrence is not part of this booking");
        }
        return requestedOccurrence;
    }
}
