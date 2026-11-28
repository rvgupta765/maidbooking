package com.rupeek.maidbooking.controller.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record PaymentRequest(@NotBlank String bookingId,
                             @Schema(type = "string", format = "local-date-time", example = "2026-12-01T09:00:00",
                                 description = "For recurring bookings, use local date-time yyyy-MM-dd'T'HH:mm:ss without a timezone suffix.")
                             LocalDateTime occurrence,
                             @NotBlank String method, @Size(max = 120) String idempotencyKey) {}
