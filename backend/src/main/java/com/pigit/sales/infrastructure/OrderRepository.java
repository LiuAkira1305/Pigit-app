package com.pigit.sales.infrastructure;

import com.pigit.sales.OrderSnapshot;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class OrderRepository {

    private final JdbcTemplate jdbc;

    public OrderRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public OrderSnapshot findSnapshot(long orderId) {
        Map<String, Object> header = jdbc.queryForMap("""
                SELECT order_id, customer_id, total_amount, payment_status, order_status
                FROM orders WHERE order_id = ?
                """, orderId);
        List<OrderSnapshot.OrderLine> lines = jdbc.query("""
                SELECT product_id, ordered_qty, delivered_qty, unit_price FROM order_details WHERE order_id = ?
                """, (rs, rowNum) -> new OrderSnapshot.OrderLine(
                rs.getLong("product_id"),
                rs.getInt("ordered_qty"),
                (Integer) rs.getObject("delivered_qty"),
                rs.getLong("unit_price")
        ), orderId);

        return new OrderSnapshot(
                ((Number) header.get("order_id")).longValue(),
                ((Number) header.get("customer_id")).longValue(),
                ((Number) header.get("total_amount")).longValue(),
                (String) header.get("payment_status"),
                (String) header.get("order_status"),
                lines
        );
    }

    public void updateStatus(long orderId, String status) {
        jdbc.update("UPDATE orders SET order_status = ? WHERE order_id = ?", status, orderId);
    }

    public void updateStatusWithNote(long orderId, String status, String note) {
        jdbc.update("UPDATE orders SET order_status = ?, note = ? WHERE order_id = ?", status, note, orderId);
    }

    public void setDeliveredQtyFromOrdered(long orderId) {
        jdbc.update("UPDATE order_details SET delivered_qty = ordered_qty WHERE order_id = ?", orderId);
    }

    public void setDeliveredQty(long orderId, int deliveredQty) {
        jdbc.update("UPDATE order_details SET delivered_qty = ? WHERE order_id = ?", deliveredQty, orderId);
    }
}