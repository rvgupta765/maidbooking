package com.rupeek.maidbooking.controller;

import com.rupeek.maidbooking.domain.enums.Gender;
import com.rupeek.maidbooking.domain.model.*;
import com.rupeek.maidbooking.service.MaidService;
import com.rupeek.maidbooking.controller.request.MaidRequest;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/maids")
public class MaidController {
    private final MaidService service;
    public MaidController(MaidService service) { this.service = service; }

    @PostMapping
    public Maid add(@Valid @RequestBody MaidRequest request) {
        return service.add(request.name(), request.locality(), request.skills(), request.price(),
            request.gender(), request.rating(), request.availability());
    }

    @GetMapping("/search")
    public List<Maid> search(@RequestParam(required=false) String locality,
                             @RequestParam(required=false) String skill,
                             @RequestParam
                             @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)
                             @Parameter(description = "Local date-time; use yyyy-MM-dd'T'HH:mm:ss without a timezone suffix.",
                                 schema = @Schema(type = "string", format = "local-date-time", example = "2026-12-01T09:00:00"))
                             LocalDateTime start,
                             @RequestParam
                             @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)
                             @Parameter(description = "Local date-time; use yyyy-MM-dd'T'HH:mm:ss without a timezone suffix.",
                                 schema = @Schema(type = "string", format = "local-date-time", example = "2026-12-01T10:00:00"))
                             LocalDateTime end,
                             @RequestParam(required=false) Double rating,
                             @RequestParam(required=false) BigDecimal maxPrice,
                             @RequestParam(required=false) Gender gender) {
        return service.discover(locality, skill, start, end, rating, maxPrice, gender);
    }
}
