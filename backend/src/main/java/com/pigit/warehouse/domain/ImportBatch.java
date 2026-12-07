package com.pigit.warehouse.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "import_batches")
public class ImportBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "import_date", nullable = false)
    private LocalDate importDate;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected ImportBatch() {
    }

    public ImportBatch(LocalDate importDate, Long supplierId, String note, Long createdBy) {
        this.importDate = importDate;
        this.supplierId = supplierId;
        this.note = note;
        this.createdBy = createdBy;
    }

    public Long getBatchId() {
        return batchId;
    }
}
