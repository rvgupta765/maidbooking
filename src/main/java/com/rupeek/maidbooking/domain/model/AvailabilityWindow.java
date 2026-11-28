package com.rupeek.maidbooking.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record AvailabilityWindow(
    @NotNull
    @Schema(type = "string", format = "local-date-time", example = "2026-12-01T09:00:00",
        description = "Local date-time in yyyy-MM-dd'T'HH:mm:ss format; omit the timezone suffix.")
    LocalDateTime start,
    @NotNull
    @Schema(type = "string", format = "local-date-time", example = "2026-12-01T18:00:00",
        description = "Must be later than start; use local date-time without a timezone suffix.")
    LocalDateTime end) {
    public AvailabilityWindow {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("Availability window requires an end after its start");
        }
    }
}
