package com.pigit.shipping.application;

import com.pigit.shipping.ShippingApi;
import com.pigit.shipping.infrastructure.ShippingReadRepository;
import com.pigit.shipping.web.dto.ShippingDtos.PayTripResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ShippingApiImpl implements ShippingApi {

    private final PayShipperTripService payShipperTripService;
    private final ShippingReadRepository shippingReadRepository;

    public ShippingApiImpl(
            PayShipperTripService payShipperTripService,
            ShippingReadRepository shippingReadRepository
    ) {
        this.payShipperTripService = payShipperTripService;
        this.shippingReadRepository = shippingReadRepository;
    }

    @Override
    public Map<String, Object> payShipperTrip(Long adminUserId, Long tripId, Long paymentAmount, String ip) {
        PayTripResponse paid = payShipperTripService.pay(adminUserId, tripId, paymentAmount, ip);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tripId", paid.tripId());
        result.put("tripCode", paid.tripCode());
        result.put("paymentAmount", paid.paymentAmount());
        result.put("paymentStatus", paid.paymentStatus());
        result.put("message", paid.message());
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TripView> listAllTrips() {
        return shippingReadRepository.listAllTrips();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TripView> listTripsForShipper(Long shipperId) {
        return shippingReadRepository.listTripsForShipper(shipperId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TripStopView> listStopsForTrip(Long tripId) {
        return shippingReadRepository.listStopsForTrip(tripId);
    }
}