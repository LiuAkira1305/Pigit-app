package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class CreateProductService {

    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;

    public CreateProductService(JdbcTemplate jdbc, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.identityApi = identityApi;
    }

    public Map<String, Object> create(Long actorUserId, Map<String, Object> body, String ip) {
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
        identityApi.audit(actorUserId, "CREATE_PRODUCT", "products", id, ip);
        return Map.of("productId", id, "message", "Đã thêm mặt hàng " + code + " thành công.");
    }
}