package com.pigit.sales.application;

import com.pigit.identity.IdentityApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class CreateOrderHandler {

    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;

    public CreateOrderHandler(JdbcTemplate jdbc, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.identityApi = identityApi;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Long handle(Long actorUserId, Map<String, Object> body, String ip) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "Đơn giao xe tải từ POS")).trim();
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Đơn hàng phải có ít nhất 1 mặt hàng.");
        }

        long totalAmount = 0;
        for (Map<String, Object> item : items) {
            int qty = ((Number) item.get("qty")).intValue();
            long unitPrice = ((Number) item.get("unitPrice")).longValue();
            totalAmount += qty * unitPrice;
        }

        jdbc.update("""
                INSERT INTO orders (customer_id, order_source, order_status, payment_status, order_date, total_amount, note, created_by, confirmed_by, confirmed_at)
                VALUES (?, 'PHONE', 'PENDING', 'DEBT', ?, ?, ?, ?, ?, UTC_TIMESTAMP())
                """, customerId, LocalDate.now(), totalAmount, note, actorUserId, actorUserId);
        Long orderId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        for (Map<String, Object> item : items) {
            Long productId = ((Number) item.get("productId")).longValue();
            int qty = ((Number) item.get("qty")).intValue();
            long unitPrice = ((Number) item.get("unitPrice")).longValue();
            jdbc.update("""
                    INSERT INTO order_details (order_id, product_id, ordered_qty, unit_price)
                    VALUES (?, ?, ?, ?)
                    """, orderId, productId, qty, unitPrice);
        }

        identityApi.audit(actorUserId, "CREATE_ORDER", "orders", orderId, ip);
        return orderId;
    }
}