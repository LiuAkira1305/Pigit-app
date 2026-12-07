package com.pigit.warehouse.infrastructure;

import com.pigit.warehouse.web.dto.response.CategoryOptionResponse;
import com.pigit.warehouse.web.dto.response.FarmOptionResponse;
import com.pigit.warehouse.web.dto.response.LotOverviewItemResponse;
import com.pigit.warehouse.web.dto.response.ProductOverviewItemResponse;
import com.pigit.warehouse.web.dto.response.SupplierOptionResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

@Repository
public class InventoryRepository {

    private final JdbcTemplate jdbc;

    public InventoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Long findDefaultCategoryId() {
        return jdbc.queryForObject("SELECT category_id FROM categories LIMIT 1", Long.class);
    }

    public Long findDefaultSupplierId() {
        return jdbc.queryForObject("SELECT supplier_id FROM suppliers LIMIT 1", Long.class);
    }

    public List<ProductOverviewItemResponse> listActiveProductsOverview() {
        return jdbc.query("""
                SELECT p.product_id, p.product_code, p.product_name, p.unit, p.unit_weight_kg,
                       p.import_price, p.sale_price, p.min_stock_alert,
                       cat.category_name, sup.supplier_name,
                       COALESCE((SELECT i.quantity FROM inventories i WHERE i.product_id = p.product_id AND i.farm_id IS NULL), 0) AS home_stock,
                       COALESCE((SELECT SUM(i.quantity) FROM inventories i WHERE i.product_id = p.product_id AND i.farm_id IS NOT NULL), 0) AS farm_stock
                FROM products p
                JOIN categories cat ON cat.category_id = p.category_id
                JOIN suppliers sup ON sup.supplier_id = p.supplier_id
                WHERE p.is_active = TRUE
                ORDER BY p.product_id ASC
                """, (rs, rowNum) -> mapProductOverview(rs));
    }

    public List<LotOverviewItemResponse> listRemainingLotsOverview() {
        return jdbc.query("""
                SELECT lb.detail_id, lb.batch_id, lb.product_id, lb.destination_farm_id,
                       lb.manufacture_date, lb.expiry_date, lb.qty_remaining,
                       DATEDIFF(lb.expiry_date, CURDATE()) AS days_left,
                       d.quantity AS initial_qty, d.unit_cost,
                       p.product_code, p.product_name, p.unit_weight_kg,
                       s.supplier_name,
                       COALESCE(f.farm_name, 'Kho Cửa hàng') AS location_name
                FROM v_lot_balances lb
                JOIN import_details d ON d.detail_id = lb.detail_id
                JOIN import_batches b ON b.batch_id = lb.batch_id
                JOIN products p ON p.product_id = lb.product_id
                JOIN suppliers s ON s.supplier_id = b.supplier_id
                LEFT JOIN farms f ON f.farm_id = lb.destination_farm_id
                WHERE lb.qty_remaining > 0
                ORDER BY lb.expiry_date ASC
                """, (rs, rowNum) -> mapLotOverview(rs));
    }

    public List<CategoryOptionResponse> listCategories() {
        return jdbc.query(
                "SELECT category_id, category_name FROM categories ORDER BY category_id",
                (rs, rowNum) -> new CategoryOptionResponse(
                        rs.getLong("category_id"),
                        rs.getString("category_name")
                )
        );
    }

    public List<SupplierOptionResponse> listSuppliers() {
        return jdbc.query(
                "SELECT supplier_id, supplier_name FROM suppliers ORDER BY supplier_id",
                (rs, rowNum) -> new SupplierOptionResponse(
                        rs.getLong("supplier_id"),
                        rs.getString("supplier_name")
                )
        );
    }

    /**
     * Farms list via direct JDBC read — temporary until FarmApi is introduced for dropdown data.
     */
    public List<FarmOptionResponse> listActiveFarms() {
        return jdbc.query(
                "SELECT farm_id, farm_name FROM farms WHERE is_active = TRUE ORDER BY farm_id",
                (rs, rowNum) -> new FarmOptionResponse(
                        rs.getLong("farm_id"),
                        rs.getString("farm_name")
                )
        );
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

    private ProductOverviewItemResponse mapProductOverview(ResultSet rs) throws SQLException {
        return new ProductOverviewItemResponse(
                rs.getLong("product_id"),
                rs.getString("product_code"),
                rs.getString("product_name"),
                rs.getString("unit"),
                rs.getBigDecimal("unit_weight_kg"),
                rs.getLong("import_price"),
                rs.getLong("sale_price"),
                rs.getInt("min_stock_alert"),
                rs.getString("category_name"),
                rs.getString("supplier_name"),
                rs.getLong("home_stock"),
                rs.getLong("farm_stock")
        );
    }

    private LotOverviewItemResponse mapLotOverview(ResultSet rs) throws SQLException {
        return new LotOverviewItemResponse(
                rs.getLong("detail_id"),
                rs.getLong("batch_id"),
                rs.getLong("product_id"),
                toNullableLong(rs.getObject("destination_farm_id")),
                toLocalDate(rs.getDate("manufacture_date")),
                toLocalDate(rs.getDate("expiry_date")),
                rs.getLong("qty_remaining"),
                rs.getLong("days_left"),
                rs.getInt("initial_qty"),
                rs.getLong("unit_cost"),
                rs.getString("product_code"),
                rs.getString("product_name"),
                rs.getBigDecimal("unit_weight_kg"),
                rs.getString("supplier_name"),
                rs.getString("location_name")
        );
    }

    private static Long toNullableLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static LocalDate toLocalDate(Date date) {
        return date != null ? date.toLocalDate() : null;
    }
}
