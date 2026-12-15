package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pigit.shipping.web.dto.ShippingDtos.PayTripResponse;

import java.util.List;
import java.util.Map;

@Service
public class PayShipperTripService {

    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;

    public PayShipperTripService(JdbcTemplate jdbc, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.identityApi = identityApi;
    }

    @Transactional
    public PayTripResponse pay(Long adminUserId, Long tripId, Long paymentAmount, String ip) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT trip_id, trip_code, payment_status, payment_amount
                FROM trips
                WHERE trip_id = ?
                FOR UPDATE
                """, tripId);
        if (rows.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy chuyến xe #" + tripId);
        }

        Map<String, Object> trip = rows.get(0);
        if ("PAID".equals(String.valueOf(trip.get("payment_status")))) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Chuyến xe " + trip.get("trip_code") + " đã được thanh toán tiền công trước đó.");
        }

        long finalAmount;
        if (paymentAmount != null) {
            if (paymentAmount < 0) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Tiền công chuyến xe không được âm.");
            }
            finalAmount = paymentAmount;
        } else if (trip.get("payment_amount") != null) {
            finalAmount = ((Number) trip.get("payment_amount")).longValue();
        } else {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Cần nhập số tiền công thanh toán (paymentAmount).");
        }

        jdbc.update("""
                UPDATE trips
                SET payment_status = 'PAID',
                    paid_at = UTC_TIMESTAMP(),
                    paid_by = ?,
                    payment_amount = ?
                WHERE trip_id = ?
                """, adminUserId, finalAmount, tripId);

        identityApi.audit(adminUserId, "PAY_SHIPPER_TRIP", "trips", tripId, ip);
        String tripCode = String.valueOf(trip.get("trip_code"));
        return new PayTripResponse(
                tripId,
                tripCode,
                finalAmount,
                "PAID",
                "Đã thanh toán tiền công chuyến " + tripCode + " thành công!"
        );
    }
}
