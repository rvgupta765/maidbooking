package com.rupeek.maidbooking.service;

import com.rupeek.maidbooking.dao.*;
import com.rupeek.maidbooking.domain.enums.*;
import com.rupeek.maidbooking.domain.model.*;
import com.rupeek.maidbooking.service.payment.gateway.*;
import com.rupeek.maidbooking.service.payment.pricing.ListedPriceStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class PaymentAndCancellationServiceTest {
    private MaidRepository maids;
    private BookingRepository bookings;
    private PaymentRepository payments;
    private PaymentService paymentService;
    private CancellationService cancellationService;
    private LocalDateTime first;
    private LocalDateTime second;
    private Booking booking;

    @BeforeEach
    void setup() {
        first = LocalDateTime.now().plusDays(3).withMinute(0).withSecond(0).withNano(0);
        second = first.plusDays(7);
        maids = new InMemoryMaidRepository();
        bookings = new InMemoryBookingRepository();
        payments = new InMemoryPaymentRepository();
        maids.save(new Maid("m1", "Asha", "Indiranagar", Set.of("cleaning"), new BigDecimal("500"),
            Gender.FEMALE, 4.8, List.of(new AvailabilityWindow(first.minusHours(1), second.plusHours(2)))));
        booking = new Booking("b1", "c1", "m1", "Asha", BookingType.RECURRING, List.of(first, second));
        bookings.save(booking);
        MockPaymentGateway gateway = new MockPaymentGateway();
        paymentService = new PaymentService(bookings, maids, payments, gateway, List.of(
            new CardPaymentProcessor(gateway), new UpiPaymentProcessor(gateway), new WalletPaymentProcessor(gateway)),
            new ListedPriceStrategy());
        cancellationService = new CancellationService(bookings, paymentService, new DefaultCancellationPolicy());
    }

    @Test
    void recurringOccurrencesAreChargedIndividuallyAndIdempotently() {
        assertThrows(IllegalArgumentException.class, () -> paymentService.pay("b1", null, "UPI", "key"));
        assertThrows(IllegalArgumentException.class, () -> paymentService.pay("b1", first, "cash", "cash-payment"));

        Payment firstPayment = paymentService.pay("b1", first, "UPI", "first-payment");
        Payment repeatedPayment = paymentService.pay("b1", first, "UPI", "first-payment");
        Payment secondPayment = paymentService.pay("b1", second, "CARD", "second-payment");

        assertEquals(firstPayment.id(), repeatedPayment.id());
        assertEquals("UPI", firstPayment.method());
        assertEquals(new BigDecimal("500.00"), firstPayment.amount());
        assertNotEquals(firstPayment.id(), secondPayment.id());
        assertEquals(2, List.of(firstPayment, secondPayment).size());
        assertThrows(IllegalArgumentException.class,
            () -> paymentService.pay("b1", second, "CARD", "first-payment"));
    }

    @Test
    void idempotencyKeyAddedToExistingPaymentCannotBeReusedElsewhere() {
        paymentService.pay("b1", first, "UPI", null);
        paymentService.pay("b1", first, "UPI", "attached-key");

        assertThrows(IllegalArgumentException.class,
            () -> paymentService.pay("b1", second, "UPI", "attached-key"));
    }

    @Test
    void cancellingPaidOccurrenceRefundsAndFreesOnlyThatOccurrence() {
        Payment payment = paymentService.pay("b1", first, "UPI", "first-payment");

        BigDecimal refund = cancellationService.cancel("b1", first);

        assertEquals(new BigDecimal("500.00"), refund);
        assertEquals(payment.id(), paymentService.pay("b1", first, "UPI", "first-payment").id());
        assertEquals(Payment.PaymentStatus.REFUNDED,
            payments.findByBookingAndOccurrence("b1", first).orElseThrow().status());
        assertEquals(List.of(second), booking.occurrences());
        assertFalse(bookings.isAvailable("m1", second, second.plusHours(1)));
        assertTrue(bookings.isAvailable("m1", first, first.plusHours(1)));
    }

    @Test
    void cancellingWholeSeriesRefundsEveryPaidOccurrence() {
        paymentService.pay("b1", first, "UPI", "first-payment");
        paymentService.pay("b1", second, "UPI", "second-payment");

        BigDecimal refund = cancellationService.cancel("b1", null);

        assertEquals(new BigDecimal("1000.00"), refund);
        assertTrue(booking.occurrences().isEmpty());
        assertEquals(BookingStatus.CANCELLED, booking.status());
        assertTrue(bookings.isAvailable("m1", first, first.plusHours(1)));
        assertTrue(bookings.isAvailable("m1", second, second.plusHours(1)));
    }

    @Test
    void cancellationPolicyControlsPartialRefund() {
        paymentService.pay("b1", first, "UPI", "first-payment");
        CancellationService halfRefundCancellation =
            new CancellationService(bookings, paymentService, (occurrence, now) -> 50);

        assertEquals(new BigDecimal("250.00"), halfRefundCancellation.cancel("b1", first));
        Payment payment = payments.findByBookingAndOccurrence("b1", first).orElseThrow();
        assertEquals(new BigDecimal("250.00"), payment.refundedAmount());
        assertEquals(Payment.PaymentStatus.PARTIALLY_REFUNDED, payment.status());
    }

    @Test
    void paymentUsesPluggablePricingStrategy() {
        MockPaymentGateway gateway = new MockPaymentGateway();
        PaymentService discountedPaymentService = new PaymentService(bookings, maids, payments,
            gateway, List.of(new UpiPaymentProcessor(gateway)), (maid, occurrence) -> maid.price().multiply(new BigDecimal("0.9")));

        Payment payment = discountedPaymentService.pay("b1", first, "UPI", "discounted-payment");

        assertEquals(new BigDecimal("450.00"), payment.amount());
    }

    @Test
    void customPricesRoundToCurrencyPrecision() {
        MockPaymentGateway gateway = new MockPaymentGateway();
        PaymentService fractionalPricing = new PaymentService(bookings, maids, payments, gateway,
            List.of(new UpiPaymentProcessor(gateway)), (maid, occurrence) -> new BigDecimal("500.005"));

        Payment payment = fractionalPricing.pay("b1", first, "UPI", "rounded-payment");

        assertEquals(new BigDecimal("500.01"), payment.amount());
    }

    @Test
    void cancellationCanResumeAfterOneRefundInSeriesFails() {
        AtomicInteger chargeCount = new AtomicInteger();
        AtomicInteger refundCount = new AtomicInteger();
        PaymentGateway gateway = new PaymentGateway() {
            public String charge(String bookingId, String method, BigDecimal amount) {
                return "payment-" + chargeCount.incrementAndGet();
            }

            public String refund(String paymentId, BigDecimal amount) {
                if (refundCount.incrementAndGet() == 2) throw new IllegalStateException("Temporary gateway failure");
                return "refund-" + paymentId;
            }
        };
        PaymentService failureAwarePayments = new PaymentService(bookings, maids, payments, gateway, List.of(
            new CardPaymentProcessor(gateway), new UpiPaymentProcessor(gateway), new WalletPaymentProcessor(gateway)),
            new ListedPriceStrategy());
        CancellationService failureAwareCancellation =
            new CancellationService(bookings, failureAwarePayments, new DefaultCancellationPolicy());
        failureAwarePayments.pay("b1", first, "UPI", "failure-first");
        failureAwarePayments.pay("b1", second, "UPI", "failure-second");

        assertThrows(IllegalStateException.class, () -> failureAwareCancellation.cancel("b1", null));
        assertEquals(BookingStatus.CONFIRMED, booking.status());
        assertEquals(Payment.PaymentStatus.REFUNDED,
            payments.findByBookingAndOccurrence("b1", first).orElseThrow().status());

        assertEquals(new BigDecimal("500.00"), failureAwareCancellation.cancel("b1", null));
        assertEquals(BookingStatus.CANCELLED, booking.status());
        assertEquals(Payment.PaymentStatus.REFUNDED,
            payments.findByBookingAndOccurrence("b1", second).orElseThrow().status());
        assertEquals(3, refundCount.get());
    }
}
