package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.SalesApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class UpdateStopStatusService {

    private final JdbcTemplate jdbc;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;

    public UpdateStopStatusService(JdbcTemplate jdbc, SalesApi salesApi, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public Map<String, Object> update(
            Long actorUserId,
            String actorRole,
            long stopId,
            Map<String, Object> body,
            String ip
    ) {
        String status = String.valueOf(body.getOrDefault("status", "")).toUpperCase();
        Map<String, Object> stop = jdbc.queryForMap("""
            SELECT ts.stop_id, ts.trip_id, ts.order_id, t.shipper_id
            FROM trip_stops ts
            JOIN trips t ON t.trip_id = ts.trip_id
            WHERE ts.stop_id = ?
        """, stopId);

        Long shipperId = ((Number) stop.get("shipper_id")).longValue();
        if ("SHIPPER".equals(actorRole) && !actorUserId.equals(shipperId)) {
            throw new SecurityException("Bạn chỉ có thể cập nhật điểm giao thuộc chuyến xe của mình.");
        }

        Long orderId = ((Number) stop.get("order_id")).longValue();

        if ("DELIVERED".equals(status)) {
            jdbc.update("UPDATE trip_stops SET stop_status = 'DELIVERED', delivered_at = UTC_TIMESTAMP() WHERE stop_id = ?", stopId);
            salesApi.recordDelivered(orderId, actorUserId);
            identityApi.audit(actorUserId, "STOP_DELIVERED", "trip_stops", stopId, ip);
            return Map.of("message", "Đã xác nhận giao đủ hàng và tự động ghi vào Sổ chính!");
        }
        if ("MISMATCH_QTY".equals(status)) {
            int deliveredQty = body.get("deliveredQty") != null ? ((Number) body.get("deliveredQty")).intValue() : 0;
            String note = String.valueOf(body.getOrDefault("note", "Giao chênh lệch số lượng")).trim();
            jdbc.update("UPDATE trip_stops SET stop_status = 'MISMATCH_QTY', delivered_at = UTC_TIMESTAMP() WHERE stop_id = ?", stopId);
            salesApi.markMismatch(orderId, deliveredQty, note);
            return Map.of("message", "Đã báo lệch số lượng về cửa hàng chờ chủ đại lý chốt sổ!");
        }

        String failReason = String.valueOf(body.getOrDefault("failReason", "Khách hẹn giao lại sau")).trim();
        if (failReason.isEmpty()) {
            failReason = "Khách hẹn giao lại sau";
        }
        jdbc.update("UPDATE trip_stops SET stop_status = 'FAILED', fail_reason = ? WHERE stop_id = ?", failReason, stopId);
        salesApi.markFailed(orderId);
        return Map.of("message", "Đã ghi nhận hẹn giao lại cho đơn #ORD-" + orderId + ".");
    }
}