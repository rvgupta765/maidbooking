package com.rupeek.maidbooking.controller.request;

import com.rupeek.maidbooking.domain.enums.BookingType;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public record BookingRequest(@NotBlank String customerName,
                             String maidId,
                             String maidName,
                             @NotNull BookingType type,
                             @ArraySchema(schema = @Schema(type = "string", format = "local-date-time",
                                 example = "2026-12-01T09:00:00",
                                 description = "Local date-time in yyyy-MM-dd'T'HH:mm:ss format; omit the timezone suffix."))
                             List<@NotNull LocalDateTime> occurrences) {}
