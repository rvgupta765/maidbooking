package com.rupeek.maidbooking.controller.response;

import java.math.BigDecimal;

public record CancellationResponse(String bookingId, BigDecimal refundedAmount) {}
