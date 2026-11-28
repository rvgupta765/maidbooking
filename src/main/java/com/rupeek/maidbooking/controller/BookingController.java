package com.rupeek.maidbooking.controller;

import com.rupeek.maidbooking.domain.model.*;
import com.rupeek.maidbooking.service.*;
import com.rupeek.maidbooking.controller.request.BookingRequest;
import com.rupeek.maidbooking.controller.request.CancellationRequest;
import com.rupeek.maidbooking.controller.request.PaymentRequest;
import com.rupeek.maidbooking.controller.response.CancellationResponse;
import com.rupeek.maidbooking.controller.response.BookingDetailsResponse;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.List;

@RestController
@RequestMapping("/bookings")
public class BookingController {
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final CancellationService cancellationService;
    private final List<BookingTypeStrategy> bookingStrategies;

    public BookingController(BookingService bookingService, PaymentService paymentService,
                             CancellationService cancellationService, List<BookingTypeStrategy> bookingStrategies) {
        this.bookingService = bookingService; this.paymentService = paymentService; this.cancellationService = cancellationService;
        this.bookingStrategies = List.copyOf(bookingStrategies);
    }

    @PostMapping
    public Booking book(@Valid @RequestBody BookingRequest request) {
        BookingTypeStrategy strategy = bookingStrategies.stream()
            .filter(candidate -> candidate.type() == request.type())
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unsupported booking type: " + request.type()));
        List<LocalDateTime> occurrences = strategy.resolveOccurrences(request.occurrences());
        return bookingService.book(request.customerName(), request.maidId(), request.maidName(),
            request.type(), occurrences);
    }

    @GetMapping("/{id}")
    public BookingDetailsResponse getBooking(
            @PathVariable
            @Parameter(description = "Booking ID returned by POST /bookings.")
            String id) {
        Booking booking = bookingService.find(id)
            .orElseThrow(() -> new NoSuchElementException("Booking not found: " + id));
        return BookingDetailsResponse.from(booking, paymentService.findByBookingId(id));
    }

    @PostMapping("/pay")
    public Payment pay(@Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(request.bookingId(), request.occurrence(), request.method(), request.idempotencyKey());
    }

    @PostMapping("/{id}/cancel")
    public CancellationResponse cancel(
            @PathVariable
            @Parameter(description = "Booking ID returned by POST /bookings.",
                schema = @Schema(example = "booking1"))
            String id,
            @RequestBody(required=false) CancellationRequest request) {
        BigDecimal refund = cancellationService.cancel(id, request == null ? null : request.occurrence());
        return new CancellationResponse(id, refund);
    }
}
