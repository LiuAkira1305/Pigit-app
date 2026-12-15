package com.pigit.warehouse.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "import_details")
public class ImportDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "detail_id")
    private Long detailId;

    @Column(name = "batch_id", nullable = false)
    private Long batchId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_cost", nullable = false)
    private long unitCost;

    @Column(name = "destination_farm_id")
    private Long destinationFarmId;

    @Column(name = "manufacture_date", nullable = false)
    private LocalDate manufactureDate;

    @Column(name = "expiry_date", insertable = false, updatable = false)
    private LocalDate expiryDate;

    protected ImportDetail() {
    }

    public static ImportDetail create(
            Long batchId,
            Long productId,
            int quantity,
            long unitCost,
            Long destinationFarmId,
            LocalDate manufactureDate
    ) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng nhập lô phải lớn hơn 0.");
        }
        if (unitCost < 0) {
            throw new IllegalArgumentException("Đơn giá nhập không được âm.");
        }
        if (manufactureDate == null) {
            throw new IllegalArgumentException("Ngày sản xuất không được để trống.");
        }
        ImportDetail d = new ImportDetail();
        d.batchId = batchId;
        d.productId = productId;
        d.quantity = quantity;
        d.unitCost = unitCost;
        d.destinationFarmId = destinationFarmId;
        d.manufactureDate = manufactureDate;
        return d;
    }

    public Long getDetailId() {
        return detailId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public Long getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getUnitCost() {
        return unitCost;
    }

    public Long getDestinationFarmId() {
        return destinationFarmId;
    }

    public LocalDate getManufactureDate() {
        return manufactureDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
