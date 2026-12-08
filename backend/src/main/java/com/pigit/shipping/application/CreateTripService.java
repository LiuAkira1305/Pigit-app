package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.domain.Trip;
import com.pigit.shipping.domain.TripStop;
import com.pigit.shipping.infrastructure.TripJpaRepository;
import com.pigit.shipping.infrastructure.TripStopJpaRepository;
import com.pigit.shipping.web.dto.request.CreateTripRequest;
import com.pigit.shipping.web.dto.response.CreateTripResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
public class CreateTripService {

    private static final long DEFAULT_PAYMENT_AMOUNT = 450000L;

    private final TripJpaRepository tripJpaRepository;
    private final TripStopJpaRepository tripStopJpaRepository;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;

    public CreateTripService(
            TripJpaRepository tripJpaRepository,
            TripStopJpaRepository tripStopJpaRepository,
            SalesApi salesApi,
            IdentityApi identityApi
    ) {
        this.tripJpaRepository = tripJpaRepository;
        this.tripStopJpaRepository = tripStopJpaRepository;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public CreateTripResponse create(Long actorUserId, CreateTripRequest request, String ip) {
        List<Long> orderIds = request.orderIds();
        if (orderIds == null || orderIds.isEmpty()) {
            throw new IllegalArgumentException("Cần chọn ít nhất 1 đơn hàng để xếp chuyến.");
        }

        if (!identityApi.isShipper(request.shipperId())) {
            throw new IllegalArgumentException("Tài khoản được chọn không phải là Tài xế giao hàng.");
        }

        long paymentAmount = request.paymentAmount() != null ? request.paymentAmount() : DEFAULT_PAYMENT_AMOUNT;
        String tripCode = "CH-" + (1000 + (int) (System.currentTimeMillis() % 8999));

        Trip trip = tripJpaRepository.save(new Trip(
                tripCode,
                request.shipperId(),
                LocalDate.now(),
                paymentAmount,
                actorUserId,
                LocalDateTime.now(ZoneOffset.UTC)
        ));
        Long tripId = trip.getTripId();

        List<TripStop> stops = new ArrayList<>(orderIds.size());
        int stopOrder = 1;
        for (Long orderId : orderIds) {
            stops.add(new TripStop(tripId, orderId, stopOrder++));
            salesApi.markDelivering(orderId);
        }
        tripStopJpaRepository.saveAll(stops);

        identityApi.audit(actorUserId, "CREATE_TRIP", "trips", tripId, ip);
        return new CreateTripResponse(tripId, tripCode, "Đã xếp chuyến " + tripCode + " thành công!");
    }
}
