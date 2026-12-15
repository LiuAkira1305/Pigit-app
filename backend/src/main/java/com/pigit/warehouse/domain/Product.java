package com.pigit.warehouse.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "product_code", nullable = false, unique = true, length = 30)
    private String productCode;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(name = "unit", nullable = false, length = 20)
    private String unit = "bao";

    @Column(name = "unit_weight_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal unitWeightKg;

    @Column(name = "import_price", nullable = false)
    private long importPrice;

    @Column(name = "sale_price", nullable = false)
    private long salePrice;

    @Column(name = "min_stock_alert", nullable = false)
    private int minStockAlert;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Product() {
    }

    public static Product create(
            String productCode,
            String productName,
            Long categoryId,
            Long supplierId,
            String unit,
            BigDecimal unitWeightKg,
            long importPrice,
            long salePrice,
            int minStockAlert,
            Instant now
    ) {
        validate(productCode, productName, categoryId, supplierId, unitWeightKg, importPrice, salePrice, minStockAlert);
        Product p = new Product();
        p.productCode = productCode.trim().toUpperCase(Locale.ROOT);
        p.productName = productName.trim();
        p.categoryId = categoryId;
        p.supplierId = supplierId;
        p.unit = (unit == null || unit.isBlank()) ? "bao" : unit.trim();
        p.unitWeightKg = unitWeightKg;
        p.importPrice = importPrice;
        p.salePrice = salePrice;
        p.minStockAlert = minStockAlert;
        p.active = true;
        p.createdAt = now;
        p.updatedAt = now;
        return p;
    }

    public void update(
            String productName,
            Long categoryId,
            Long supplierId,
            String unit,
            BigDecimal unitWeightKg,
            long importPrice,
            long salePrice,
            int minStockAlert,
            Instant now
    ) {
        validate(this.productCode, productName, categoryId, supplierId, unitWeightKg, importPrice, salePrice, minStockAlert);
        this.productName = productName.trim();
        this.categoryId = categoryId;
        this.supplierId = supplierId;
        this.unit = (unit == null || unit.isBlank()) ? "bao" : unit.trim();
        this.unitWeightKg = unitWeightKg;
        this.importPrice = importPrice;
        this.salePrice = salePrice;
        this.minStockAlert = minStockAlert;
        this.updatedAt = now;
    }

    public void softDelete(Instant now) {
        this.active = false;
        this.deletedAt = now;
        this.updatedAt = now;
    }

    private static void validate(
            String productCode,
            String productName,
            Long categoryId,
            Long supplierId,
            BigDecimal unitWeightKg,
            long importPrice,
            long salePrice,
            int minStockAlert
    ) {
        if (productCode == null || productCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã sản phẩm không được để trống.");
        }
        if (productName == null || productName.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống.");
        }
        if (categoryId == null) {
            throw new IllegalArgumentException("Danh mục sản phẩm là bắt buộc.");
        }
        if (supplierId == null) {
            throw new IllegalArgumentException("Nhà cung cấp là bắt buộc.");
        }
        if (unitWeightKg == null || unitWeightKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Khối lượng đơn vị phải lớn hơn 0.");
        }
        if (importPrice < 0 || salePrice < 0 || minStockAlert < 0) {
            throw new IllegalArgumentException("Giá nhập, giá bán và ngưỡng cảnh báo tồn không được âm.");
        }
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public String getProductName() {
        return productName;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getUnitWeightKg() {
        return unitWeightKg;
    }

    public long getImportPrice() {
        return importPrice;
    }

    public long getSalePrice() {
        return salePrice;
    }

    public int getMinStockAlert() {
        return minStockAlert;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
