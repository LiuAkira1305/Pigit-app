package com.pigit.shipping;

public interface ShippingApi {

    void payShipperTrip(Long adminUserId, Long tripId, String ip);
}