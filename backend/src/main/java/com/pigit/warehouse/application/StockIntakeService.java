package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class StockIntakeService {

    private final JdbcTemplate jdbc;
    private final WarehouseApiImpl warehouseApi;
    private final IdentityApi identityApi;

    public StockIntakeService(JdbcTemplate jdbc, WarehouseApiImpl warehouseApi, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.warehouseApi = warehouseApi;
        this.identityApi = identityApi;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> intake(Long actorUserId, Map<String, Object> body, String ip) {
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
                importDate, supplierId, note, actorUserId);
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

            warehouseApi.upsertInventory(productId, destFarmId, qty);
            jdbc.update("""
                    INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, import_detail_id, note, created_by)
                    VALUES (?, ?, ?, 'IMPORT', ?, ?, ?)
                    """, productId, destFarmId, qty, detailId, note, actorUserId);

            totalBags += qty;
        }

        identityApi.audit(actorUserId, "STOCK_INTAKE", "import_batches", batchId, ip);
        return Map.of("batchId", batchId, "totalBags", totalBags, "message", "Đã nhập thành công +" + totalBags + " bao vào kho!");
    }
}