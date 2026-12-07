package com.pigit.warehouse.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "product_code", nullable = false, length = 30, unique = true)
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
    private Long importPrice = 0L;

    @Column(name = "sale_price", nullable = false)
    private Long salePrice = 0L;

    @Column(name = "min_stock_alert", nullable = false)
    private Integer minStockAlert = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = Boolean.TRUE;

    protected Product() {
    }

    public Product(
            String productCode,
            String productName,
            Long categoryId,
            Long supplierId,
            BigDecimal unitWeightKg,
            Long importPrice,
            Long salePrice,
            Integer minStockAlert
    ) {
        this.productCode = productCode;
        this.productName = productName;
        this.categoryId = categoryId;
        this.supplierId = supplierId;
        this.unit = "bao";
        this.unitWeightKg = unitWeightKg;
        this.importPrice = importPrice;
        this.salePrice = salePrice;
        this.minStockAlert = minStockAlert;
        this.isActive = Boolean.TRUE;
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
}
