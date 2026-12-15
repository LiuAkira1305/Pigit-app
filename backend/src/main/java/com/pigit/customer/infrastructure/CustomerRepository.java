package com.pigit.customer.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Customer-owned tables only: {@code customers}.
 * Cross-module reads (ledger/orders/products) live in the reporting module.
 */
@Repository
public class CustomerRepository {

    private final JdbcTemplate jdbc;

    public CustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> listActiveBasic() {
        return jdbc.queryForList("""
                SELECT customer_id, full_name, phone, address_text, user_id,
                       tier, is_active, note
                FROM customers
                WHERE is_active = TRUE
                ORDER BY customer_id ASC
                """);
    }

    public long countActive() {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE is_active = TRUE",
                Long.class
        );
        return count != null ? count : 0L;
    }

    public Optional<Map<String, Object>> findById(Long customerId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT customer_id, full_name, phone, address_text, user_id,
                       tier, is_active, note
                FROM customers
                WHERE customer_id = ?
                """, customerId);
        return rows.stream().findFirst();
    }

    public Long insertCustomer(
            String name,
            String phone,
            String address,
            String tier,
            String note,
            Long userId
    ) {
        jdbc.update("""
                INSERT INTO customers (full_name, phone, address_text, tier, note, user_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """, name, phone, address, tier, note, userId);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void updateCustomer(
            Long customerId,
            String name,
            String phone,
            String address,
            String tier,
            String note
    ) {
        int updated = jdbc.update("""
                UPDATE customers
                SET full_name = ?, phone = ?, address_text = ?, tier = ?, note = ?
                WHERE customer_id = ? AND is_active = TRUE
                """, name, phone, address, tier, note, customerId);
        if (updated == 0) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng #" + customerId);
        }
    }

    public void softDelete(Long customerId) {
        int updated = jdbc.update(
                "UPDATE customers SET is_active = FALSE, user_id = NULL WHERE customer_id = ? AND is_active = TRUE",
                customerId
        );
        if (updated == 0) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng #" + customerId);
        }
    }

    public void linkUser(Long customerId, Long userId) {
        int updated = jdbc.update(
                "UPDATE customers SET user_id = ? WHERE customer_id = ? AND is_active = TRUE",
                userId, customerId
        );
        if (updated == 0) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng #" + customerId);
        }
    }

    public void unlinkUser(Long customerId) {
        jdbc.update("UPDATE customers SET user_id = NULL WHERE customer_id = ?", customerId);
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

    public boolean isUserLinkedToOtherCustomer(Long userId, Long excludeCustomerId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE user_id = ? AND customer_id <> ?",
                Integer.class,
                userId,
                excludeCustomerId != null ? excludeCustomerId : -1L
        );
        return count != null && count > 0;
    }
}
