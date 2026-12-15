package com.pigit.warehouse.application;

import com.pigit.shared.web.jdbc.JdbcRows;
import com.pigit.warehouse.web.dto.WarehouseDtos.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Warehouse-owned overview reads only (products/categories/suppliers/inventories/lots).
 * Farm dropdown / farm display names belong in reporting (avoids farm↔warehouse cycle).
 */
@Service
public class WarehouseOverviewService {

    private final JdbcTemplate jdbc;

    public WarehouseOverviewService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public WarehouseOverviewResponse overview() {
        List<Map<String, Object>> products = jdbc.queryForList("""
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
                """);

        List<Map<String, Object>> lots = jdbc.queryForList("""
                SELECT lb.detail_id, lb.batch_id, lb.product_id, lb.destination_farm_id,
                       lb.manufacture_date, lb.expiry_date, lb.qty_remaining,
                       DATEDIFF(lb.expiry_date, CURDATE()) AS days_left,
                       d.quantity AS initial_qty, d.unit_cost,
                       p.product_code, p.product_name, p.unit_weight_kg,
                       s.supplier_name,
                       CASE WHEN lb.destination_farm_id IS NULL THEN 'Kho Cửa hàng'
                            ELSE CONCAT('Trại #', lb.destination_farm_id) END AS location_name
                FROM v_lot_balances lb
                JOIN import_details d ON d.detail_id = lb.detail_id
                JOIN import_batches b ON b.batch_id = lb.batch_id
                JOIN products p ON p.product_id = lb.product_id
                JOIN suppliers s ON s.supplier_id = b.supplier_id
                WHERE lb.qty_remaining > 0
                ORDER BY lb.expiry_date ASC
                """);

        List<Map<String, Object>> categories = jdbc.queryForList(
                "SELECT category_id, category_name FROM categories ORDER BY category_id"
        );
        List<Map<String, Object>> suppliers = jdbc.queryForList(
                "SELECT supplier_id, supplier_name FROM suppliers ORDER BY supplier_id"
        );

        return new WarehouseOverviewResponse(
                JdbcRows.many(products, OverviewProductRow.class),
                JdbcRows.many(lots, OverviewLotRow.class),
                JdbcRows.many(categories, OverviewCategoryRow.class),
                JdbcRows.many(suppliers, OverviewSupplierRow.class)
        );
    }
}
