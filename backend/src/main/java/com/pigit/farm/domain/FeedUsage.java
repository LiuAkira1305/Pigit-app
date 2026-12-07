package com.pigit.farm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "feed_usages")
public class FeedUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "usage_id")
    private Long usageId;

    @Column(name = "farm_id", nullable = false)
    private Long farmId;

    @Column(name = "pen_id")
    private Long penId;

    @Column(name = "allocation_id")
    private Long allocationId;

    @Column(name = "source", nullable = false, length = 20)
    private String source = "WAREHOUSE";

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "feed_name", length = 150)
    private String feedName;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "unit", nullable = false, length = 20)
    private String unit = "bao";

    @Column(name = "unit_cost", nullable = false)
    private Long unitCost = 0L;

    @Column(name = "usage_date", nullable = false)
    private LocalDate usageDate;

    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FeedUsage() {
    }

    public FeedUsage(
            Long farmId,
            Long penId,
            Long allocationId,
            Long productId,
            Integer quantity,
            Long unitCost,
            LocalDate usageDate,
            Long recordedBy
    ) {
        this.farmId = farmId;
        this.penId = penId;
        this.allocationId = allocationId;
        this.source = "WAREHOUSE";
        this.productId = productId;
        this.quantity = quantity;
        this.unit = "bao";
        this.unitCost = unitCost;
        this.usageDate = usageDate;
        this.recordedBy = recordedBy;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.source == null || this.source.isBlank()) {
            this.source = "WAREHOUSE";
        }
        if (this.unit == null || this.unit.isBlank()) {
            this.unit = "bao";
        }
        if (this.unitCost == null) {
            this.unitCost = 0L;
        }
        if (this.usageDate == null) {
            this.usageDate = LocalDate.now();
        }
    }

    public Long getUsageId() {
        return usageId;
    }

    public Long getFarmId() {
        return farmId;
    }

    public Long getPenId() {
        return penId;
    }

    public Long getAllocationId() {
        return allocationId;
    }

    public String getSource() {
        return source;
    }

    public Long getProductId() {
        return productId;
    }

    public String getFeedName() {
        return feedName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public Long getUnitCost() {
        return unitCost;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public Long getRecordedBy() {
        return recordedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
