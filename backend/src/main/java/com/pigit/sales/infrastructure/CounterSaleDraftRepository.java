package com.pigit.sales.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CounterSaleDraftRepository {

    private final JdbcTemplate jdbc;

    public CounterSaleDraftRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void save(long draftId, long cashAmount, List<Item> items) {
        jdbc.update(
                "INSERT INTO draft_counter_sales (draft_id, cash_amount) VALUES (?, ?)",
                draftId, cashAmount
        );
        for (Item item : items) {
            jdbc.update(
                    """
                    INSERT INTO draft_counter_sale_items (draft_id, product_id, qty, unit_price)
                    VALUES (?, ?, ?, ?)
                    """,
                    draftId, item.productId(), item.qty(), item.unitPrice()
            );
        }
    }

    public boolean exists(long draftId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM draft_counter_sales WHERE draft_id = ?",
                Integer.class, draftId
        );
        return n != null && n > 0;
    }

    public Optional<Long> findCashAmount(long draftId) {
        List<Long> rows = jdbc.query(
                "SELECT cash_amount FROM draft_counter_sales WHERE draft_id = ?",
                (rs, i) -> rs.getLong("cash_amount"),
                draftId
        );
        return rows.stream().findFirst();
    }

    public List<Item> findItems(long draftId) {
        return jdbc.query(
                """
                SELECT product_id, qty, unit_price
                FROM draft_counter_sale_items
                WHERE draft_id = ?
                ORDER BY item_id ASC
                """,
                (rs, i) -> new Item(rs.getLong("product_id"), rs.getInt("qty"), rs.getLong("unit_price")),
                draftId
        );
    }

    public Map<Long, Long> cashByDraftIds(List<Long> draftIds) {
        if (draftIds == null || draftIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", draftIds.stream().map(id -> "?").toList());
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT draft_id, cash_amount FROM draft_counter_sales WHERE draft_id IN (" + placeholders + ")",
                draftIds.toArray()
        );
        java.util.LinkedHashMap<Long, Long> map = new java.util.LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            map.put(((Number) row.get("draft_id")).longValue(), ((Number) row.get("cash_amount")).longValue());
        }
        return map;
    }

    public record Item(Long productId, int qty, long unitPrice) {
    }
}
