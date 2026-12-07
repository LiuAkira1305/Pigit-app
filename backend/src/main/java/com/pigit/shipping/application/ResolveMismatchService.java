package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.SalesApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class ResolveMismatchService {

    private final JdbcTemplate jdbc;
    private final LedgerApi ledgerApi;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;

    public ResolveMismatchService(
            JdbcTemplate jdbc,
            LedgerApi ledgerApi,
            SalesApi salesApi,
            IdentityApi identityApi
    ) {
        this.jdbc = jdbc;
        this.ledgerApi = ledgerApi;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public Map<String, Object> resolve(Long adminId, long stopId, String ip) {
        Map<String, Object> stop = jdbc.queryForMap("""
            SELECT ts.order_id, o.customer_id,
                   COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                   COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_bags
            FROM trip_stops ts
            JOIN orders o ON o.order_id = ts.order_id
            JOIN order_details od ON od.order_id = o.order_id
            WHERE ts.stop_id = ?
            GROUP BY ts.order_id, o.customer_id
        """, stopId);

        Long orderId = ((Number) stop.get("order_id")).longValue();
        Long customerId = ((Number) stop.get("customer_id")).longValue();
        long actualAmount = ((Number) stop.get("actual_amount")).longValue();
        int deliveredBags = ((Number) stop.get("delivered_bags")).intValue();

        if (ledgerApi.hasLedgerForOrder(orderId)) {
            throw new IllegalStateException("Đơn hàng này đã được chốt vào Sổ chính trước đó.");
        }

        Long ledgerId = ledgerApi.postManualDeliveryMismatch(
                customerId,
                orderId,
                actualAmount,
                "Chốt giao lệch · Thực nhận " + deliveredBags + " bao (#ORD-" + orderId + ")",
                adminId
        );

        jdbc.update("UPDATE trip_stops SET stop_status = 'DELIVERED' WHERE stop_id = ?", stopId);
        salesApi.finalizeMismatchDelivery(orderId);

        identityApi.audit(adminId, "RESOLVE_MISMATCH", "main_ledgers", ledgerId, ip);
        return Map.of("ledgerId", ledgerId, "message", "Đã chốt đơn lệch vào Sổ chính (#SC-" + ledgerId + ")!");
    }
}