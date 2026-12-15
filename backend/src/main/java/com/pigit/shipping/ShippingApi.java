package com.pigit.shipping;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ShippingApi {

    record TripView(
            Long tripId,
            String tripCode,
            Long shipperId,
            LocalDate tripDate,
            String tripStatus,
            Long paymentAmount,
            String paymentStatus,
            int stopCount
    ) {
    }

    record TripStopView(
            Long stopId,
            Long tripId,
            Long orderId,
            int stopOrder,
            String stopStatus,
            String failReason,
            Instant deliveredAt
    ) {
    }

    Map<String, Object> payShipperTrip(Long adminUserId, Long tripId, Long paymentAmount, String ip);

    List<TripView> listAllTrips();

    List<TripView> listTripsForShipper(Long shipperId);

    List<TripStopView> listStopsForTrip(Long tripId);
}