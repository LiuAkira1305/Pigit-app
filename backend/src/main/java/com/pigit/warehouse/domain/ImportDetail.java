package com.pigit.warehouse.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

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
    private Integer quantity;

    @Column(name = "unit_cost", nullable = false)
    private Long unitCost;

    @Column(name = "destination_farm_id")
    private Long destinationFarmId;

    @Column(name = "manufacture_date", nullable = false)
    private LocalDate manufactureDate;

    @Column(name = "expiry_date", insertable = false, updatable = false)
    private LocalDate expiryDate;

    protected ImportDetail() {
    }

    public ImportDetail(
            Long batchId,
            Long productId,
            Integer quantity,
            Long unitCost,
            Long destinationFarmId,
            LocalDate manufactureDate
    ) {
        this.batchId = batchId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.destinationFarmId = destinationFarmId;
        this.manufactureDate = manufactureDate;
    }

    public Long getDetailId() {
        return detailId;
    }
}
