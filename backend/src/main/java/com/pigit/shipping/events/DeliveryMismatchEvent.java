package com.pigit.shipping.events;

public record DeliveryMismatchEvent(
        Long tripId,
        Long stopId,
        Long orderId,
        Long customerId,
        String note,
        Long actorUserId
) {
}
