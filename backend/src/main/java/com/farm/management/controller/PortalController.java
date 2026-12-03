package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final JdbcTemplate jdbc;

    public PortalController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public Map<String, Object> myPortal(@AuthenticationPrincipal UserPrincipal principal) {
        // IDOR protection: CUSTOMER strictly gets their own customer_id derived from JWT user_id
        List<Map<String, Object>> custRows = "CUSTOMER".equals(principal.roleCode())
                ? jdbc.queryForList("""
                    SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.tier, c.is_active,
                           COALESCE(vb.current_debt, 0) AS current_debt,
                           COALESCE(vb.total_paid, 0) AS total_paid
                    FROM customers c
                    LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                    WHERE c.user_id = ?
                    LIMIT 1
                """, principal.userId())
                : jdbc.queryForList("""
                    SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.tier, c.is_active,
                           COALESCE(vb.current_debt, 0) AS current_debt,
                           COALESCE(vb.total_paid, 0) AS total_paid
                    FROM customers c
                    LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                    WHERE c.user_id IS NOT NULL
                    ORDER BY c.customer_id ASC
                    LIMIT 1
                """);

        if (custRows.isEmpty()) {
            throw new IllegalArgumentException("Tài khoản chưa được liên kết với hồ sơ khách hàng.");
        }

        Map<String, Object> profile = custRows.get(0);
        Long customerId = ((Number) profile.get("customer_id")).longValue();

        Long totalPurchased = jdbc.queryForObject("""
            SELECT COALESCE(SUM(amount), 0)
            FROM main_ledgers
            WHERE customer_id = ? AND transaction_type = 'DEBT'
        """, Long.class, customerId);
        profile.put("total_purchased", totalPurchased != null ? totalPurchased : 0L);

        List<Map<String, Object>> orders = jdbc.queryForList("""
            SELECT o.order_id, o.order_status, o.order_date, o.total_amount, o.note,
                   t.trip_code, u.full_name AS shipper_name, u.phone AS shipper_phone,
                   GROUP_CONCAT(CONCAT(p.product_name, ' (', od.ordered_qty, ' bao)') SEPARATOR ' · ') AS items_summary,
                   COALESCE(SUM(od.ordered_qty), 0) AS ordered_qty,
                   COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_qty
            FROM orders o
            LEFT JOIN order_details od ON od.order_id = o.order_id
            LEFT JOIN products p ON p.product_id = od.product_id
            LEFT JOIN trip_stops ts ON ts.order_id = o.order_id
            LEFT JOIN trips t ON t.trip_id = ts.trip_id
            LEFT JOIN users u ON u.user_id = t.shipper_id
            WHERE o.customer_id = ?
            GROUP BY o.order_id, o.order_status, o.order_date, o.total_amount, o.note, t.trip_code, u.full_name, u.phone
            ORDER BY o.order_id DESC
        """, customerId);

        List<Map<String, Object>> repayments = jdbc.queryForList("""
            SELECT l.ledger_id, l.amount, l.note, l.transaction_date, l.source_type,
                   COALESCE(u.full_name, 'Hệ thống') AS collector_name
            FROM main_ledgers l
            LEFT JOIN users u ON u.user_id = l.created_by
            WHERE l.customer_id = ? AND l.transaction_type = 'PAYMENT'
            ORDER BY l.ledger_id DESC
        """, customerId);

        return Map.of("profile", profile, "orders", orders, "repayments", repayments);
    }
}
