package com.pigit.sales;

/**
 * Published when a customer places an App order awaiting admin confirmation.
 */
public record OrderAwaitingConfirmation(
        Long orderId,
        Long customerId,
        long totalAmount,
        String paymentStatus
) {
}
