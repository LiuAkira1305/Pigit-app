package com.pigit.shared.events;

/**
 * Published when scheduled reconciliation detects inventory or pig-qty drift.
 */
public record InventoryDriftDetected(
        String checkType,
        String message,
        int driftCount
) {
}
