package com.pigit.warehouse;

import java.time.LocalDate;

/**
 * Published by the stock alert job when a lot is within the near-expiry window.
 */
public record ExpiringLotDetected(
        Long detailId,
        Long productId,
        String productCode,
        String productName,
        LocalDate expiryDate,
        long qtyRemaining,
        int daysLeft
) {
}
