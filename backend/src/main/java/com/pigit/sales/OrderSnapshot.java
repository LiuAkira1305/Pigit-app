package com.pigit.sales;

import java.util.List;

public record OrderSnapshot(
        Long orderId,
        Long customerId,
        long totalAmount,
        String paymentStatus,
        String orderStatus,
        List<OrderLine> lines
) {
    public record OrderLine(Long productId, int orderedQty, Integer deliveredQty, long unitPrice) {
    }
}