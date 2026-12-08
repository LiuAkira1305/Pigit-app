package com.pigit.shipping.application;

import com.pigit.shipping.ShipperTripSummary;
import com.pigit.shipping.ShippingApi;
import com.pigit.shipping.infrastructure.ShippingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShippingApiImpl implements ShippingApi {

    private final PayShipperTripService payShipperTripService;
    private final ShippingRepository shippingRepository;

    public ShippingApiImpl(
            PayShipperTripService payShipperTripService,
            ShippingRepository shippingRepository
    ) {
        this.payShipperTripService = payShipperTripService;
        this.shippingRepository = shippingRepository;
    }

    @Override
    @Transactional
    public void payShipperTrip(Long adminUserId, Long tripId, String ip) {
        payShipperTripService.pay(adminUserId, tripId, ip);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipperTripSummary> listShipperTrips(Long shipperIdOrNull) {
        return shippingRepository.listShipperTripSummaries(shipperIdOrNull);
    }
}
