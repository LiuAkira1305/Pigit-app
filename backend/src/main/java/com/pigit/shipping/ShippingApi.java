package com.pigit.shipping;

import java.util.List;

public interface ShippingApi {

    void payShipperTrip(Long adminUserId, Long tripId, String ip);

    List<ShipperTripSummary> listShipperTrips(Long shipperIdOrNull);
}
