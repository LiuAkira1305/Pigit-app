package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pigit.shipping.web.dto.ShippingDtos.CompleteTripResponse;

import java.util.List;
import java.util.Map;

@Service
public class CompleteTripService {

    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;

    public CompleteTripService(JdbcTemplate jdbc, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.identityApi = identityApi;
    }

    @Transactional
    public CompleteTripResponse complete(Long actorUserId, Long tripId, String ip) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT trip_id, trip_code, trip_status
                FROM trips
                WHERE trip_id = ?
                FOR UPDATE
                """, tripId);
        if (rows.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy chuyến xe #" + tripId);
        }
        Map<String, Object> trip = rows.get(0);
        String tripStatus = String.valueOf(trip.get("trip_status"));
        if ("COMPLETED_LOCKED".equals(tripStatus)) {
            throw BusinessException.conflict(ErrorCode.TRIP_LOCKED, "Chuyến xe này đã được hoàn tất và khóa trước đó.");
        }

        Integer pendingCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM trip_stops WHERE trip_id = ? AND stop_status = 'PENDING'",
                Integer.class, tripId
        );
        if (pendingCount != null && pendingCount > 0) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Không thể khóa chuyến: vẫn còn " + pendingCount + " điểm giao đang ở trạng thái PENDING.");
        }

        jdbc.update("""
                UPDATE trips
                SET trip_status = 'COMPLETED_LOCKED', end_time = UTC_TIMESTAMP()
                WHERE trip_id = ?
                """, tripId);

        identityApi.audit(actorUserId, "COMPLETE_TRIP", "trips", tripId, ip);
        String tripCode = String.valueOf(trip.get("trip_code"));
        return new CompleteTripResponse(
                tripId,
                tripCode,
                "COMPLETED_LOCKED",
                "Đã hoàn tất và khóa chuyến xe " + tripCode + "!"
        );
    }
}
