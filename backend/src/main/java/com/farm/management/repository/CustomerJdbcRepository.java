package com.farm.management.repository;

import org.springframework.stereotype.Repository;

import com.farm.management.dto.request.CreateCustomerRequest;
import com.farm.management.dto.response.CustomerResponse;
import com.farm.management.dto.response.CustomerResponse.PurchaseItem;
import com.farm.management.dto.response.CustomerResponse.RecentLedgerItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import lombok.RequiredArgsConstructor;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

@Repository 
@RequiredArgsConstructor 
public class CustomerJdbcRepository {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public List<CustomerResponse> findAllActiveCustomers() {
        List<CustomerResponse> customers = jdbc.query("""
            SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.user_id,
                    c.credit_limit, c.tier, c.is_active, c.note,
                    COALESCE(vb.current_debt, 0) AS current_debt,
                    COALESCE(vb.total_paid, 0) AS total_paid
            FROM customers c
            LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
            WHERE c.is_active = TRUE
            ORDER BY c.customer_id ASC
        """, (rs, rowNum) -> 
            CustomerResponse.builder()
                .customerId(rs.getLong("customer_id"))
                .fullName(rs.getString("full_name"))
                .phone(rs.getString("phone"))
                .addressText(rs.getString("address_text"))
                .creditLimit(rs.getLong("credit_limit"))
                .currentDebt(rs.getLong("current_debt"))
                .totalPaid(rs.getLong("total_paid"))
                .userId(rs.getObject("user_id", Long.class))
                .isActive(rs.getBoolean("is_active"))
                .tier(rs.getString("tier"))
                .note(rs.getString("note"))
                .build()
        );
        
        if (customers.isEmpty()) return customers;

        List<Long> customerIds = customers.stream().map(CustomerResponse::getCustomerId).toList();

        Map<Long, List<PurchaseItem>> purchasesByCustomer = findPurchasesByCustomerIds(customerIds);

        Map<Long, List<RecentLedgerItem>> ledgersByCustomer = findRecentLedgersByCustomerIds(customerIds);

        for (CustomerResponse customer : customers) {
            Long cid = customer.getCustomerId();
            customer.setPurchases(purchasesByCustomer.getOrDefault(cid, List.of()));
            customer.setRecentLedgers(ledgersByCustomer.getOrDefault(cid, List.of()));
        }

        return customers;
    }

    private Map<Long, List<PurchaseItem>> findPurchasesByCustomerIds(List<Long> customerIds) {
        MapSqlParameterSource params = new MapSqlParameterSource("customerIds", customerIds);
        Map<Long, List<PurchaseItem>> result = new HashMap<>();

        namedJdbc.query("""
                SELECT vp.customer_id, p.product_code, p.product_name, vp.total_qty, vp.total_weight_kg
                FROM v_customer_purchases vp
                JOIN products p ON p.product_id = vp.product_id
                WHERE vp.customer_id IN (:customerIds)
                """, params, rs -> {
            Long cid = rs.getLong("customer_id");
            PurchaseItem item = new PurchaseItem(
                    rs.getString("product_code"),
                    rs.getString("product_name"),
                    rs.getLong("total_qty"),
                    rs.getBigDecimal("total_weight_kg")
            );
            result.computeIfAbsent(cid, k -> new ArrayList<>()).add(item);
        });

        return result;
    }

    private Map<Long, List<RecentLedgerItem>> findRecentLedgersByCustomerIds(List<Long> customerIds) {
        MapSqlParameterSource params = new MapSqlParameterSource("customerIds", customerIds);
        Map<Long, List<RecentLedgerItem>> result = new HashMap<>();

        namedJdbc.query("""
                SELECT customer_id, ledger_id, transaction_type, amount, source_type, note, transaction_date
                FROM (
                    SELECT customer_id, ledger_id, transaction_type, amount, source_type, note, transaction_date,
                        ROW_NUMBER() OVER (PARTITION BY customer_id ORDER BY ledger_id DESC) AS rn
                    FROM main_ledgers
                    WHERE customer_id IN (:customerIds)
                ) t
                WHERE rn <= 5
                ORDER BY customer_id ASC, ledger_id DESC
                """, params, rs -> {
            Long cid = rs.getLong("customer_id");
            RecentLedgerItem item = new RecentLedgerItem(
                    rs.getLong("ledger_id"),
                    rs.getString("transaction_type"),
                    rs.getLong("amount"),
                    rs.getString("source_type"),
                    rs.getString("note"),
                    rs.getString("transaction_date")
            );
            result.computeIfAbsent(cid, k -> new ArrayList<>()).add(item);
        });

        return result;
    }

    public Long insertCustomer(CreateCustomerRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO customers (full_name, phone, address_text, credit_limit, tier, note)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.getName().trim());
            ps.setString(2, request.getPhone().trim());
            ps.setString(3, request.getAddress().trim());
            ps.setLong(4, request.getCreditLimit());
            ps.setString(5, request.getTier() != null ? request.getTier().trim() : "Hộ chăn nuôi lẻ");
            ps.setString(6, request.getNote() != null ? request.getNote().trim() : "");
            return ps;
        }, keyHolder);

        return Objects.requireNonNull(keyHolder.getKey(), "Không thể lấy customer_id vừa tạo.").longValue();
    }

    public int updateCreditLimit(Long customerId, Long creditLimit) {
        return jdbc.update(
                "UPDATE customers SET credit_limit = ? WHERE customer_id = ?",
                creditLimit,
                customerId
        );
    }
}
