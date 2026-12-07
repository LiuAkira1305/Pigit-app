package com.pigit.customer.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CustomerRepository {

    private final JdbcTemplate jdbc;

    public CustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // TODO(reporting): move ledger/product aggregates out of customer list into reporting module.
    public List<Map<String, Object>> listActiveWithBalances() {
        List<Map<String, Object>> customers = jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.user_id,
                       c.credit_limit, c.tier, c.is_active, c.note,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.is_active = TRUE
                ORDER BY c.customer_id ASC
                """);

        for (Map<String, Object> c : customers) {
            Long cid = ((Number) c.get("customer_id")).longValue();
            c.put("recentLedgers", jdbc.queryForList("""
                    SELECT ledger_id, transaction_type, amount, source_type, note, transaction_date
                    FROM main_ledgers
                    WHERE customer_id = ?
                    ORDER BY ledger_id DESC
                    LIMIT 5
                    """, cid));
            c.put("purchases", jdbc.queryForList("""
                    SELECT p.product_code, p.product_name, vp.total_qty, vp.total_weight_kg
                    FROM v_customer_purchases vp
                    JOIN products p ON p.product_id = vp.product_id
                    WHERE vp.customer_id = ?
                    """, cid));
        }
        return customers;
    }

    public Long insertCustomer(String name, String phone, String address, long creditLimit, String tier, String note) {
        jdbc.update("""
                INSERT INTO customers (full_name, phone, address_text, credit_limit, tier, note)
                VALUES (?, ?, ?, ?, ?, ?)
                """, name, phone, address, creditLimit, tier, note);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void updateCreditLimit(Long customerId, long limit) {
        jdbc.update("UPDATE customers SET credit_limit = ? WHERE customer_id = ?", limit, customerId);
    }

    public Optional<Long> findIdByUserId(Long userId) {
        List<Long> ids = jdbc.query(
                "SELECT customer_id FROM customers WHERE user_id = ? LIMIT 1",
                (rs, rowNum) -> rs.getLong("customer_id"),
                userId
        );
        return ids.stream().findFirst();
    }

    public boolean exists(Long customerId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE customer_id = ? AND is_active = TRUE",
                Integer.class,
                customerId
        );
        return count != null && count > 0;
    }

    public List<Map<String, Object>> findPortalProfileForCustomerUser(Long userId) {
        return jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.tier, c.is_active,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.user_id = ?
                LIMIT 1
                """, userId);
    }

    public List<Map<String, Object>> findFirstLinkedPortalProfile() {
        return jdbc.queryForList("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.tier, c.is_active,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.user_id IS NOT NULL
                ORDER BY c.customer_id ASC
                LIMIT 1
                """);
    }

    // TODO(reporting): portal order/ledger reads cross module boundaries temporarily.
    public Long sumCustomerDebtPurchases(Long customerId) {
        Long total = jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount), 0)
                FROM main_ledgers
                WHERE customer_id = ? AND transaction_type = 'DEBT'
                """, Long.class, customerId);
        return total != null ? total : 0L;
    }

    public List<Map<String, Object>> listCustomerOrders(Long customerId) {
        return jdbc.queryForList("""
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
    }

    public List<Map<String, Object>> listCustomerRepayments(Long customerId) {
        return jdbc.queryForList("""
                SELECT l.ledger_id, l.amount, l.note, l.transaction_date, l.source_type,
                       COALESCE(u.full_name, 'Hệ thống') AS collector_name
                FROM main_ledgers l
                LEFT JOIN users u ON u.user_id = l.created_by
                WHERE l.customer_id = ? AND l.transaction_type = 'PAYMENT'
                ORDER BY l.ledger_id DESC
                """, customerId);
    }
}