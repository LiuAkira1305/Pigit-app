package com.pigit.shipping.application;

import com.pigit.shipping.ShippingApi;
import org.springframework.stereotype.Service;

@Service
public class ShippingApiImpl implements ShippingApi {

    private final PayShipperTripService payShipperTripService;

    public ShippingApiImpl(PayShipperTripService payShipperTripService) {
        this.payShipperTripService = payShipperTripService;
    }

    @Override
    public void payShipperTrip(Long adminUserId, Long tripId, String ip) {
        payShipperTripService.pay(adminUserId, tripId, ip);
    }
}