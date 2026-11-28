package com.rupeek.maidbooking.service;

import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class DefaultCancellationPolicy implements CancellationPolicy {
    public double refundPercentage(LocalDateTime occurrence, LocalDateTime now) {
        return now.plusHours(24).isBefore(occurrence) ? 100.0 : 50.0;
    }
}
