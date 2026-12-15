package com.pigit.shipping.events;

public record DeliveryCompletedEvent(
        Long tripId,
        Long stopId,
        Long orderId,
        Long customerId,
        String paymentStatus,
        long actualAmount,
        Long actorUserId
) {
}
