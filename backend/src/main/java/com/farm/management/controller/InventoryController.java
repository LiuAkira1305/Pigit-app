package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public InventoryController(JdbcTemplate jdbc, AuditService auditService) {
        this.jdbc = jdbc;
        this.auditService = auditService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public Map<String, Object> overview() {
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
                   COALESCE(f.farm_name, 'Kho Cửa hàng') AS location_name
            FROM v_lot_balances lb
            JOIN import_details d ON d.detail_id = lb.detail_id
            JOIN import_batches b ON b.batch_id = lb.batch_id
            JOIN products p ON p.product_id = lb.product_id
            JOIN suppliers s ON s.supplier_id = b.supplier_id
            LEFT JOIN farms f ON f.farm_id = lb.destination_farm_id
            WHERE lb.qty_remaining > 0
            ORDER BY lb.expiry_date ASC
        """);

        List<Map<String, Object>> categories = jdbc.queryForList("SELECT category_id, category_name FROM categories ORDER BY category_id");
        List<Map<String, Object>> suppliers = jdbc.queryForList("SELECT supplier_id, supplier_name FROM suppliers ORDER BY supplier_id");
        List<Map<String, Object>> farms = jdbc.queryForList("SELECT farm_id, farm_name FROM farms WHERE is_active = TRUE ORDER BY farm_id");

        return Map.of(
                "products", products,
                "lots", lots,
                "categories", categories,
                "suppliers", suppliers,
                "farms", farms
        );
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> createProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String code = String.valueOf(body.getOrDefault("code", "")).trim().toUpperCase();
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        double weightKg = body.get("weightKg") != null ? ((Number) body.get("weightKg")).doubleValue() : 25.0;
        long importPrice = body.get("importPrice") != null ? ((Number) body.get("importPrice")).longValue() : 0L;
        long salePrice = body.get("salePrice") != null ? ((Number) body.get("salePrice")).longValue() : 0L;
        int minStock = body.get("minStockAlert") != null ? ((Number) body.get("minStockAlert")).intValue() : 50;

        Long categoryId = jdbc.queryForObject("SELECT category_id FROM categories LIMIT 1", Long.class);
        Long supplierId = jdbc.queryForObject("SELECT supplier_id FROM suppliers LIMIT 1", Long.class);

        if (code.isEmpty() || name.isEmpty()) {
            throw new IllegalArgumentException("Mã cám và tên mặt hàng là bắt buộc.");
        }

        jdbc.update("""
            INSERT INTO products (product_code, product_name, category_id, supplier_id, unit, unit_weight_kg, import_price, sale_price, min_stock_alert)
            VALUES (?, ?, ?, ?, 'bao', ?, ?, ?, ?)
        """, code, name, categoryId, supplierId, weightKg, importPrice, salePrice, minStock);

        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        auditService.log(principal.userId(), "CREATE_PRODUCT", "products", id, request.getRemoteAddr());
        return Map.of("productId", id, "message", "Đã thêm mặt hàng " + code + " thành công.");
    }

    @PostMapping("/intake")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> createIntake(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long supplierId = body.get("supplierId") != null
                ? ((Number) body.get("supplierId")).longValue()
                : jdbc.queryForObject("SELECT supplier_id FROM suppliers LIMIT 1", Long.class);
        LocalDate importDate = body.get("importDate") != null
                ? LocalDate.parse(String.valueOf(body.get("importDate")))
                : LocalDate.now();
        String note = String.valueOf(body.getOrDefault("note", "Nhập hàng từ nhà máy")).trim();
        List<Map<String, Object>> lines = (List<Map<String, Object>>) body.get("lines");

        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Phiếu nhập phải có ít nhất 1 dòng hàng.");
        }

        jdbc.update("INSERT INTO import_batches (import_date, supplier_id, note, created_by) VALUES (?, ?, ?, ?)",
                importDate, supplierId, note, principal.userId());
        Long batchId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        int totalBags = 0;
        for (Map<String, Object> line : lines) {
            Long productId = ((Number) line.get("productId")).longValue();
            int qty = ((Number) line.get("qty")).intValue();
            long unitCost = ((Number) line.get("unitCost")).longValue();
            Long destFarmId = line.get("farmId") != null && !String.valueOf(line.get("farmId")).isBlank()
                    ? ((Number) line.get("farmId")).longValue()
                    : null;
            LocalDate mfgDate = line.get("mfgDate") != null
                    ? LocalDate.parse(String.valueOf(line.get("mfgDate")))
                    : LocalDate.now();

            jdbc.update("""
                INSERT INTO import_details (batch_id, product_id, quantity, unit_cost, destination_farm_id, manufacture_date)
                VALUES (?, ?, ?, ?, ?, ?)
            """, batchId, productId, qty, unitCost, destFarmId, mfgDate);
            Long detailId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

            jdbc.update("""
                INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, import_detail_id, note, created_by)
                VALUES (?, ?, ?, 'IMPORT', ?, ?, ?)
            """, productId, destFarmId, qty, detailId, note, principal.userId());

            upsertInventory(productId, destFarmId, qty);
            totalBags += qty;
        }

        auditService.log(principal.userId(), "STOCK_INTAKE", "import_batches", batchId, request.getRemoteAddr());
        return Map.of("batchId", batchId, "totalBags", totalBags, "message", "Đã nhập thành công +" + totalBags + " bao vào kho!");
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Transactional
    public Map<String, Object> transferToFarm(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long productId = ((Number) body.get("productId")).longValue();
        Long toFarmId = ((Number) body.get("farmId")).longValue();
        int qty = ((Number) body.get("qty")).intValue();
        if (qty <= 0) {
            throw new IllegalArgumentException("Số bao chuyển phải lớn hơn 0.");
        }

        jdbc.update("""
            INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, note, created_by)
            VALUES (?, NULL, ?, 'TRANSFER_OUT', 'Xuất chuyển sang trại heo', ?)
        """, productId, -qty, principal.userId());

        jdbc.update("""
            INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, note, created_by)
            VALUES (?, ?, ?, 'TRANSFER_IN', 'Nhận cám từ kho cửa hàng', ?)
        """, productId, toFarmId, qty, principal.userId());

        upsertInventory(productId, null, -qty);
        upsertInventory(productId, toFarmId, qty);

        auditService.log(principal.userId(), "STOCK_TRANSFER", "inventories", productId, request.getRemoteAddr());
        return Map.of("message", "Đã chuyển " + qty + " bao cám về kho trại thành công!");
    }

    private void upsertInventory(Long productId, Long farmId, int delta) {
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
}
