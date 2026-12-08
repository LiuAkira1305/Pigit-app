package com.pigit.shipping;

import java.time.LocalDate;

public record ShipperTripSummary(
        Long tripId,
        String tripCode,
        LocalDate tripDate,
        String tripStatus,
        Long paymentAmount,
        String paymentStatus,
        String shipperName,
        Long stopCount
) {
}
