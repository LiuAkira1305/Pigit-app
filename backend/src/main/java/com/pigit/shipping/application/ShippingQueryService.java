package com.pigit.shipping.application;

import com.pigit.identity.UserPrincipal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ShippingQueryService {

    private final JdbcTemplate jdbc;

    public ShippingQueryService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> overview(UserPrincipal principal) {
        boolean isShipper = "SHIPPER".equals(principal.roleCode());

        List<Map<String, Object>> pendingOrders = isShipper
                ? List.of()
                : jdbc.queryForList("""
                    SELECT o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note,
                           c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                           COALESCE(SUM(od.ordered_qty), 0) AS total_bags,
                           COALESCE(SUM(od.ordered_qty * p.unit_weight_kg), 0) AS total_weight_kg,
                           GROUP_CONCAT(CONCAT(od.ordered_qty, ' bao ', p.product_code) SEPARATOR ' · ') AS items_summary
                    FROM orders o
                    JOIN customers c ON c.customer_id = o.customer_id
                    LEFT JOIN order_details od ON od.order_id = o.order_id
                    LEFT JOIN products p ON p.product_id = od.product_id
                    WHERE o.order_status IN ('PENDING', 'AWAITING_CONFIRMATION')
                    GROUP BY o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note, c.full_name, c.phone, c.address_text
                    ORDER BY o.order_id DESC
                """);

        List<Map<String, Object>> trips = isShipper
                ? jdbc.queryForList("""
                    SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                           t.payment_amount, t.payment_status,
                           u.full_name AS shipper_name, u.phone AS shipper_phone
                    FROM trips t JOIN users u ON u.user_id = t.shipper_id
                    WHERE t.shipper_id = ?
                    ORDER BY t.trip_id DESC
                """, principal.userId())
                : jdbc.queryForList("""
                    SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                           t.payment_amount, t.payment_status,
                           u.full_name AS shipper_name, u.phone AS shipper_phone
                    FROM trips t JOIN users u ON u.user_id = t.shipper_id
                    ORDER BY t.trip_id DESC
                """);

        for (Map<String, Object> trip : trips) {
            Long tripId = ((Number) trip.get("trip_id")).longValue();
            trip.put("stops", jdbc.queryForList("""
                SELECT ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                       o.total_amount, o.note AS order_note,
                       c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                       COALESCE(SUM(od.ordered_qty), 0) AS ordered_qty,
                       COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_qty,
                       COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                       GROUP_CONCAT(CONCAT(p.product_name, ' (', od.ordered_qty, ' bao)') SEPARATOR ' · ') AS product_summary
                FROM trip_stops ts
                JOIN orders o ON o.order_id = ts.order_id
                JOIN customers c ON c.customer_id = o.customer_id
                LEFT JOIN order_details od ON od.order_id = o.order_id
                LEFT JOIN products p ON p.product_id = od.product_id
                WHERE ts.trip_id = ?
                GROUP BY ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                         o.total_amount, o.note, c.full_name, c.phone, c.address_text
                ORDER BY ts.stop_order ASC
            """, tripId));
        }

        List<Map<String, Object>> shippers = jdbc.queryForList("""
            SELECT u.user_id, u.full_name, u.phone
            FROM users u JOIN roles r ON r.role_id = u.role_id
            WHERE r.role_code = 'SHIPPER' AND u.is_active = TRUE
        """);

        return Map.of("pendingOrders", pendingOrders, "trips", trips, "shippers", shippers);
    }
}