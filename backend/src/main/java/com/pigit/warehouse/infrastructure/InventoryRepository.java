package com.pigit.warehouse.infrastructure;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Repository
public class InventoryRepository {

    public record LotAllocation(Long importDetailId, int quantity) {
    }

    private final JdbcTemplate jdbc;

    public InventoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Acquires row-level locks on {@code inventories} strictly in {@code product_id ASC} order
     * to prevent deadlocks during multi-product order issuance (Architecture 1.10).
     */
    public void lockInventoryRowsInProductOrder(List<Long> productIds, Long farmId) {
        if (productIds == null || productIds.isEmpty()) {
            return;
        }
        List<Long> sortedDistinct = productIds.stream().distinct().sorted().toList();
        long locKey = farmId == null ? 0L : farmId;
        String placeholders = String.join(",", Collections.nCopies(sortedDistinct.size(), "?"));
        List<Object> params = new ArrayList<>(sortedDistinct.size() + 1);
        params.addAll(sortedDistinct);
        params.add(locKey);

        jdbc.queryForList(
                "SELECT inventory_id FROM inventories WHERE product_id IN (" + placeholders + ") AND location_key = ? ORDER BY product_id ASC FOR UPDATE",
                Long.class,
                params.toArray()
        );
    }

    /**
     * Atomic positive increment (upsert) on {@code inventories}.
     */
    public void addInventory(Long productId, Long farmId, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Số lượng cộng tồn kho phải lớn hơn 0.");
        }
        long locKey = farmId == null ? 0L : farmId;
        int updated = jdbc.update(
                "UPDATE inventories SET quantity = quantity + ?, version = version + 1 WHERE product_id = ? AND location_key = ?",
                qty, productId, locKey
        );
        if (updated == 0) {
            jdbc.update(
                    "INSERT INTO inventories (product_id, farm_id, quantity) VALUES (?, ?, ?)",
                    productId, farmId, qty
            );
        }
    }

    /**
     * Atomic stock deduction: NEVER clamps to 0. Throws {@code INSUFFICIENT_STOCK} if stock is insufficient.
     */
    public void deductAtomic(Long productId, Long farmId, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Số lượng trừ tồn kho phải lớn hơn 0.");
        }
        if (!tryDeductAtomic(productId, farmId, qty)) {
            throw BusinessException.conflict(
                    ErrorCode.INSUFFICIENT_STOCK,
                    "Số lượng tồn kho của sản phẩm #" + productId + " không đủ để xuất " + qty + " đơn vị."
            );
        }
    }

    public boolean tryDeductAtomic(Long productId, Long farmId, int qty) {
        long locKey = farmId == null ? 0L : farmId;
        int updated = jdbc.update(
                "UPDATE inventories SET quantity = quantity - ?, version = version + 1 WHERE product_id = ? AND location_key = ? AND quantity >= ?",
                qty, productId, locKey, qty
        );
        return updated > 0;
    }

    /**
     * Computes FIFO lot deductions ordered by {@code expiry_date ASC, detail_id ASC}
     * so {@code v_lot_balances} and {@code v_expiring_lots} remain accurate.
     */
    public List<LotAllocation> allocateFifo(Long productId, Long farmId, int requiredQty) {
        List<LotRow> lots = farmId == null
                ? jdbc.query("""
                        SELECT detail_id, qty_remaining
                        FROM v_lot_balances
                        WHERE product_id = ? AND destination_farm_id IS NULL AND qty_remaining > 0
                        ORDER BY expiry_date ASC, detail_id ASC
                        """, (rs, i) -> new LotRow(rs.getLong("detail_id"), rs.getInt("qty_remaining")), productId)
                : jdbc.query("""
                        SELECT detail_id, qty_remaining
                        FROM v_lot_balances
                        WHERE product_id = ? AND destination_farm_id = ? AND qty_remaining > 0
                        ORDER BY expiry_date ASC, detail_id ASC
                        """, (rs, i) -> new LotRow(rs.getLong("detail_id"), rs.getInt("qty_remaining")), productId, farmId);

        List<LotAllocation> allocations = new ArrayList<>();
        int remaining = requiredQty;
        for (LotRow lot : lots) {
            if (remaining <= 0) {
                break;
            }
            int take = Math.min(remaining, lot.qtyRemaining());
            if (take > 0) {
                allocations.add(new LotAllocation(lot.detailId(), take));
                remaining -= take;
            }
        }
        if (remaining > 0) {
            // Residual stock (e.g. transferred stock without a local import_detail) still posts a movement
            // so v_stock_balances stays 100% consistent with inventories.
            allocations.add(new LotAllocation(null, remaining));
        }
        return allocations;
    }

    private record LotRow(long detailId, int qtyRemaining) {
    }
}
