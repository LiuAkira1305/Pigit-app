package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.SalesApi;
import com.pigit.shared.time.BusinessClock;
import com.pigit.shipping.web.dto.ShippingDtos.CreateTripRequest;
import com.pigit.shipping.web.dto.ShippingDtos.TripIdMessageResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateTripService {

    private final JdbcTemplate jdbc;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public CreateTripService(JdbcTemplate jdbc, SalesApi salesApi, IdentityApi identityApi, BusinessClock clock) {
        this.jdbc = jdbc;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public TripIdMessageResponse create(Long actorUserId, CreateTripRequest body, String ip) {
        Long shipperId = body.shipperId();
        long paymentAmount = body.paymentAmount() != null ? body.paymentAmount() : 450_000L;
        if (body.orderIds() == null || body.orderIds().isEmpty()) {
            throw new IllegalArgumentException("Cần chọn ít nhất 1 đơn hàng để xếp chuyến.");
        }

        if (!identityApi.isShipper(shipperId)) {
            throw new IllegalArgumentException("Tài khoản được chọn không phải là Tài xế giao hàng.");
        }

        String tripCode = "CH-" + (1000 + (int) (System.currentTimeMillis() % 8999));
        jdbc.update("""
                INSERT INTO trips (trip_code, shipper_id, trip_date, trip_status, payment_amount, payment_status, created_by)
                VALUES (?, ?, ?, 'ACTIVE', ?, 'UNPAID', ?)
                """, tripCode, shipperId, clock.today(), paymentAmount, actorUserId);
        Long tripId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        int stopOrder = 1;
        for (Long orderId : body.orderIds()) {
            jdbc.update("INSERT INTO trip_stops (trip_id, order_id, stop_order, stop_status) VALUES (?, ?, ?, 'PENDING')",
                    tripId, orderId, stopOrder++);
            salesApi.markDelivering(orderId);
        }

        identityApi.audit(actorUserId, "CREATE_TRIP", "trips", tripId, ip);
        return new TripIdMessageResponse(tripId, tripCode, "Đã xếp chuyến " + tripCode + " thành công!");
    }
}