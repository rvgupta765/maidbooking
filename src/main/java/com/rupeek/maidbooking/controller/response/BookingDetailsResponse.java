package com.rupeek.maidbooking.controller.response;

import com.rupeek.maidbooking.domain.enums.BookingStatus;
import com.rupeek.maidbooking.domain.enums.BookingType;
import com.rupeek.maidbooking.domain.model.Booking;
import com.rupeek.maidbooking.domain.model.Payment;
import java.time.LocalDateTime;
import java.util.List;

public record BookingDetailsResponse(String id, String customerId, String customerName, String maidId,
                                     String maidName, BookingType type, BookingStatus status,
                                     List<LocalDateTime> occurrences, List<Payment> payments) {
    public static BookingDetailsResponse from(Booking booking, List<Payment> payments) {
        return new BookingDetailsResponse(booking.id(), booking.customerId(), booking.customerName(),
            booking.maidId(), booking.maidName(), booking.type(), booking.status(), booking.occurrences(),
            List.copyOf(payments));
    }
}
