package com.pigit.warehouse;

/**
 * Published by the stock alert job when home warehouse stock is at or below min alert.
 */
public record LowStockDetected(
        Long productId,
        String productCode,
        String productName,
        long homeStock,
        int minStockAlert
) {
}
