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
@Table(name = "pig_batch_allocations")
public class PigBatchAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "allocation_id")
    private Long allocationId;

    @Column(name = "import_batch_id", nullable = false)
    private Long importBatchId;

    @Column(name = "pen_id", nullable = false)
    private Long penId;

    @Column(name = "allocated_date", nullable = false)
    private LocalDate allocatedDate;

    @Column(name = "initial_qty", nullable = false)
    private Integer initialQty;

    @Column(name = "current_qty", nullable = false)
    private Integer currentQty;

    @Column(name = "actual_export_date")
    private LocalDate actualExportDate;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "RAISING";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected PigBatchAllocation() {
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null || this.status.isBlank()) {
            this.status = "RAISING";
        }
    }

    public Long getAllocationId() {
        return allocationId;
    }

    public Long getImportBatchId() {
        return importBatchId;
    }

    public Long getPenId() {
        return penId;
    }

    public LocalDate getAllocatedDate() {
        return allocatedDate;
    }

    public Integer getInitialQty() {
        return initialQty;
    }

    public Integer getCurrentQty() {
        return currentQty;
    }

    public void setCurrentQty(Integer currentQty) {
        this.currentQty = currentQty;
    }

    public LocalDate getActualExportDate() {
        return actualExportDate;
    }

    public void setActualExportDate(LocalDate actualExportDate) {
        this.actualExportDate = actualExportDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
