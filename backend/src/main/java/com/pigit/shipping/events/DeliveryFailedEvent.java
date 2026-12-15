package com.pigit.shipping.events;

public record DeliveryFailedEvent(
        Long tripId,
        Long stopId,
        Long orderId,
        Long customerId,
        String failReason,
        Long actorUserId
) {
}
