package com.rupeek.maidbooking.controller.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record CancellationRequest(
    @Schema(type = "string", format = "local-date-time", example = "2026-12-01T09:00:00",
        description = "Optional occurrence to cancel; use local date-time yyyy-MM-dd'T'HH:mm:ss without a timezone suffix.")
    LocalDateTime occurrence) {}
