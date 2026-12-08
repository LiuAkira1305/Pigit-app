package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shipping.domain.Trip;
import com.pigit.shipping.infrastructure.TripJpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class PayShipperTripService {

    private final TripJpaRepository tripJpaRepository;
    private final IdentityApi identityApi;

    public PayShipperTripService(TripJpaRepository tripJpaRepository, IdentityApi identityApi) {
        this.tripJpaRepository = tripJpaRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public void pay(Long adminUserId, Long tripId, String ip) {
        Trip trip = tripJpaRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chuyến giao hàng."));
        trip.markPaid(adminUserId, LocalDateTime.now(ZoneOffset.UTC));
        tripJpaRepository.save(trip);
        identityApi.audit(adminUserId, "PAY_SHIPPER_TRIP", "trips", tripId, ip);
    }
}
