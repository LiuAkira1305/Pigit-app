package com.pigit.customer.infrastructure;

import com.pigit.customer.web.dto.response.CustomerLedgerItemResponse;
import com.pigit.customer.web.dto.response.CustomerPurchaseItemResponse;
import com.pigit.customer.web.dto.response.CustomerSummaryResponse;
import com.pigit.customer.web.dto.response.PortalOrderResponse;
import com.pigit.customer.web.dto.response.PortalProfileResponse;
import com.pigit.customer.web.dto.response.PortalRepaymentResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CustomerRepository {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public CustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    // TODO(reporting): move ledger/product aggregates out of customer list into reporting module.
    public List<CustomerSummaryResponse> listActiveWithBalances() {
        List<CustomerBaseRow> baseRows = jdbc.query("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.user_id,
                    c.credit_limit, c.tier, c.is_active, c.note,
                    COALESCE(vb.current_debt, 0) AS current_debt,
                    COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.is_active = TRUE
                ORDER BY c.customer_id ASC
                """, (rs, rowNum) -> new CustomerBaseRow(
                rs.getLong("customer_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("address_text"),
                getNullableLong(rs, "user_id"),
                rs.getLong("credit_limit"),
                rs.getString("tier"),
                rs.getBoolean("is_active"),
                rs.getString("note"),
                rs.getBigDecimal("current_debt"),
                rs.getBigDecimal("total_paid")
        ));

        if (baseRows.isEmpty()) {
            return List.of();
        }

        List<Long> customerIds = baseRows.stream().map(CustomerBaseRow::customerId).toList();
        Map<Long, List<CustomerLedgerItemResponse>> ledgersByCustomer = fetchRecentLedgersBatch(customerIds);
        Map<Long, List<CustomerPurchaseItemResponse>> purchasesByCustomer = fetchPurchasesBatch(customerIds);

        return baseRows.stream()
                .map(row -> new CustomerSummaryResponse(
                        row.customerId(),
                        row.fullName(),
                        row.phone(),
                        row.addressText(),
                        row.userId(),
                        row.creditLimit(),
                        row.tier(),
                        row.isActive(),
                        row.note(),
                        row.currentDebt(),
                        row.totalPaid(),
                        ledgersByCustomer.getOrDefault(row.customerId(), List.of()),
                        purchasesByCustomer.getOrDefault(row.customerId(), List.of())
                ))
                .toList();
    }

    private Map<Long, List<CustomerLedgerItemResponse>> fetchRecentLedgersBatch(List<Long> customerIds) {
        MapSqlParameterSource params = new MapSqlParameterSource("ids", customerIds);
        Map<Long, List<CustomerLedgerItemResponse>> grouped = new HashMap<>();

        namedJdbc.query("""
                SELECT customer_id, ledger_id, transaction_type, amount, source_type, note, transaction_date
                FROM (
                    SELECT customer_id, ledger_id, transaction_type, amount, source_type, note, transaction_date,
                           ROW_NUMBER() OVER (PARTITION BY customer_id ORDER BY ledger_id DESC) AS rn
                    FROM main_ledgers
                    WHERE customer_id IN (:ids)
                ) ranked
                WHERE rn <= 5
                ORDER BY customer_id ASC, ledger_id DESC
                """, params, rs -> {
            long cid = rs.getLong("customer_id");
            grouped.computeIfAbsent(cid, k -> new ArrayList<>()).add(new CustomerLedgerItemResponse(
                    rs.getLong("ledger_id"),
                    rs.getString("transaction_type"),
                    rs.getBigDecimal("amount"),
                    rs.getString("source_type"),
                    rs.getString("note"),
                    getNullableDateTime(rs, "transaction_date")
            ));
        });

        return grouped;
    }

    private Map<Long, List<CustomerPurchaseItemResponse>> fetchPurchasesBatch(List<Long> customerIds) {
        MapSqlParameterSource params = new MapSqlParameterSource("ids", customerIds);
        Map<Long, List<CustomerPurchaseItemResponse>> grouped = new HashMap<>();

        namedJdbc.query("""
                SELECT vp.customer_id, p.product_code, p.product_name, vp.total_qty, vp.total_weight_kg
                FROM v_customer_purchases vp
                JOIN products p ON p.product_id = vp.product_id
                WHERE vp.customer_id IN (:ids)
                """, params, rs -> {
            long cid = rs.getLong("customer_id");
            grouped.computeIfAbsent(cid, k -> new ArrayList<>()).add(new CustomerPurchaseItemResponse(
                    rs.getString("product_code"),
                    rs.getString("product_name"),
                    rs.getBigDecimal("total_qty"),
                    rs.getBigDecimal("total_weight_kg")
            ));
        });

        return grouped;
    }

    public Optional<PortalProfileResponse> findPortalProfileForCustomerUser(Long userId) {
        List<PortalProfileResponse> rows = jdbc.query("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.tier, c.is_active,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.user_id = ?
                LIMIT 1
                """, (rs, rowNum) -> mapPortalProfile(rs), userId);
        return rows.stream().findFirst();
    }

    public Optional<PortalProfileResponse> findFirstLinkedPortalProfile() {
        List<PortalProfileResponse> rows = jdbc.query("""
                SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.tier, c.is_active,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       COALESCE(vb.total_paid, 0) AS total_paid
                FROM customers c
                LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
                WHERE c.user_id IS NOT NULL
                ORDER BY c.customer_id ASC
                LIMIT 1
                """, (rs, rowNum) -> mapPortalProfile(rs));
        return rows.stream().findFirst();
    }

    // TODO(reporting): portal order/ledger reads cross module boundaries temporarily.
    public BigDecimal sumCustomerDebtPurchases(Long customerId) {
        BigDecimal total = jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount), 0)
                FROM main_ledgers
                WHERE customer_id = ? AND transaction_type = 'DEBT'
                """, BigDecimal.class, customerId);
        return total != null ? total : BigDecimal.ZERO;
    }

    public List<PortalOrderResponse> listCustomerOrders(Long customerId) {
        return jdbc.query("""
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
                """, (rs, rowNum) -> new PortalOrderResponse(
                rs.getLong("order_id"),
                rs.getString("order_status"),
                getNullableDateTime(rs, "order_date"),
                rs.getBigDecimal("total_amount"),
                rs.getString("note"),
                rs.getString("trip_code"),
                rs.getString("shipper_name"),
                rs.getString("shipper_phone"),
                rs.getString("items_summary"),
                rs.getBigDecimal("ordered_qty"),
                rs.getBigDecimal("delivered_qty")
        ), customerId);
    }

    public List<PortalRepaymentResponse> listCustomerRepayments(Long customerId) {
        return jdbc.query("""
                SELECT l.ledger_id, l.amount, l.note, l.transaction_date, l.source_type,
                       COALESCE(u.full_name, 'Hệ thống') AS collector_name
                FROM main_ledgers l
                LEFT JOIN users u ON u.user_id = l.created_by
                WHERE l.customer_id = ? AND l.transaction_type = 'PAYMENT'
                ORDER BY l.ledger_id DESC
                """, (rs, rowNum) -> new PortalRepaymentResponse(
                rs.getLong("ledger_id"),
                rs.getBigDecimal("amount"),
                rs.getString("note"),
                getNullableDateTime(rs, "transaction_date"),
                rs.getString("source_type"),
                rs.getString("collector_name")
        ), customerId);
    }

    private static PortalProfileResponse mapPortalProfile(ResultSet rs) throws SQLException {
        return new PortalProfileResponse(
                rs.getLong("customer_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("address_text"),
                rs.getLong("credit_limit"),
                rs.getString("tier"),
                rs.getBoolean("is_active"),
                rs.getBigDecimal("current_debt"),
                rs.getBigDecimal("total_paid"),
                BigDecimal.ZERO
        );
    }

    private static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    private record CustomerBaseRow(
            Long customerId,
            String fullName,
            String phone,
            String addressText,
            Long userId,
            Long creditLimit,
            String tier,
            Boolean isActive,
            String note,
            BigDecimal currentDebt,
            BigDecimal totalPaid
    ) {
    }
}
