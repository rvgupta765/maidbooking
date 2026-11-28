package com.rupeek.maidbooking.service;

import java.time.LocalDateTime;

public interface CancellationPolicy {
    double refundPercentage(LocalDateTime occurrence, LocalDateTime now);
}
