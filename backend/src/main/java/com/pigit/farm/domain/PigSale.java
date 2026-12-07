package com.pigit.farm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "pig_sales")
public class PigSale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sale_id")
    private Long saleId;

    @Column(name = "allocation_id", nullable = false)
    private Long allocationId;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(name = "qty", nullable = false)
    private Integer qty;

    @Column(name = "total_weight_kg", precision = 10, scale = 2)
    private BigDecimal totalWeightKg;

    @Column(name = "total_revenue", nullable = false)
    private Long totalRevenue;

    @Column(name = "buyer", length = 200)
    private String buyer;

    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;

    protected PigSale() {
    }

    public PigSale(
            Long allocationId,
            LocalDate saleDate,
            Integer qty,
            BigDecimal totalWeightKg,
            Long totalRevenue,
            String buyer,
            Long recordedBy
    ) {
        this.allocationId = allocationId;
        this.saleDate = saleDate;
        this.qty = qty;
        this.totalWeightKg = totalWeightKg;
        this.totalRevenue = totalRevenue;
        this.buyer = buyer;
        this.recordedBy = recordedBy;
    }

    @PrePersist
    void onCreate() {
        if (this.saleDate == null) {
            this.saleDate = LocalDate.now();
        }
    }

    public Long getSaleId() {
        return saleId;
    }

    public Long getAllocationId() {
        return allocationId;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public Integer getQty() {
        return qty;
    }

    public BigDecimal getTotalWeightKg() {
        return totalWeightKg;
    }

    public Long getTotalRevenue() {
        return totalRevenue;
    }

    public String getBuyer() {
        return buyer;
    }

    public Long getRecordedBy() {
        return recordedBy;
    }
}
