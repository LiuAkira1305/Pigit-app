package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.SalesApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class CreateTripService {

    private final JdbcTemplate jdbc;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;

    public CreateTripService(JdbcTemplate jdbc, SalesApi salesApi, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> create(Long actorUserId, Map<String, Object> body, String ip) {
        Long shipperId = ((Number) body.get("shipperId")).longValue();
        long paymentAmount = body.get("paymentAmount") != null ? ((Number) body.get("paymentAmount")).longValue() : 450000L;
        List<Number> orderIds = (List<Number>) body.get("orderIds");
        if (orderIds == null || orderIds.isEmpty()) {
            throw new IllegalArgumentException("Cần chọn ít nhất 1 đơn hàng để xếp chuyến.");
        }

        if (!identityApi.isShipper(shipperId)) {
            throw new IllegalArgumentException("Tài khoản được chọn không phải là Tài xế giao hàng.");
        }

        String tripCode = "CH-" + (1000 + (int) (System.currentTimeMillis() % 8999));
        jdbc.update("""
                INSERT INTO trips (trip_code, shipper_id, trip_date, trip_status, payment_amount, payment_status, created_by)
                VALUES (?, ?, ?, 'ACTIVE', ?, 'UNPAID', ?)
                """, tripCode, shipperId, LocalDate.now(), paymentAmount, actorUserId);
        Long tripId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        int stopOrder = 1;
        for (Number oid : orderIds) {
            long orderId = oid.longValue();
            jdbc.update("INSERT INTO trip_stops (trip_id, order_id, stop_order, stop_status) VALUES (?, ?, ?, 'PENDING')",
                    tripId, orderId, stopOrder++);
            salesApi.markDelivering(orderId);
        }

        identityApi.audit(actorUserId, "CREATE_TRIP", "trips", tripId, ip);
        return Map.of("tripId", tripId, "tripCode", tripCode, "message", "Đã xếp chuyến " + tripCode + " thành công!");
    }
}