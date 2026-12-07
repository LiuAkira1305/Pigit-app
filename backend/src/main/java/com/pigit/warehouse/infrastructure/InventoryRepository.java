package com.pigit.warehouse.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryRepository {

    private final JdbcTemplate jdbc;

    public InventoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void upsertInventory(Long productId, Long farmId, int delta) {
        long locKey = farmId == null ? 0L : farmId;
        int updated = jdbc.update(
                "UPDATE inventories SET quantity = quantity + ?, version = version + 1 WHERE product_id = ? AND location_key = ?",
                delta, productId, locKey
        );
        if (updated == 0) {
            if (delta < 0) {
                throw new IllegalStateException("Tồn kho không đủ để thực hiện thao tác này.");
            }
            jdbc.update("INSERT INTO inventories (product_id, farm_id, quantity) VALUES (?, ?, ?)", productId, farmId, delta);
        }
    }

    public void deductHomeStock(long productId, int qty) {
        jdbc.update(
                "UPDATE inventories SET quantity = GREATEST(0, quantity - ?), version = version + 1 WHERE product_id = ? AND location_key = 0",
                qty, productId
        );
    }

    public void recordMovement(
            Long productId,
            Long farmId,
            int qtyChange,
            String reason,
            Long importDetailId,
            Long orderId,
            String note,
            Long createdBy
    ) {
        jdbc.update("""
                INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, import_detail_id, order_id, note, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, productId, farmId, qtyChange, reason, importDetailId, orderId, note, createdBy);
    }

    public void recordFeedIssue(Long feedUsageId, Long productId, Long farmId, int bags, Long createdBy) {
        jdbc.update("""
                INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, feed_usage_id, note, created_by)
                VALUES (?, ?, ?, 'FEED_ISSUE', ?, 'Xuất cám cho heo ăn tại chuồng', ?)
                """, productId, farmId, -bags, feedUsageId, createdBy);
    }

    public void deductFeedStock(long productId, long farmId, int bags) {
        int updated = jdbc.update(
                "UPDATE inventories SET quantity = quantity - ?, version = version + 1 WHERE product_id = ? AND location_key = ? AND quantity >= ?",
                bags, productId, farmId, bags
        );
        if (updated == 0) {
            int homeUpdated = jdbc.update(
                    "UPDATE inventories SET quantity = quantity - ?, version = version + 1 WHERE product_id = ? AND location_key = 0 AND quantity >= ?",
                    bags, productId, bags
            );
            if (homeUpdated == 0) {
                throw new IllegalStateException("Tồn kho cám không đủ để xuất " + bags + " bao.");
            }
        }
    }
}