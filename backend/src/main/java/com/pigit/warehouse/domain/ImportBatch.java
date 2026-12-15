package com.pigit.warehouse.domain;

import jakarta.persistence.*;

import java.time.Instant;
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

    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ImportBatch() {
    }

    public static ImportBatch create(LocalDate importDate, Long supplierId, String note, Long createdBy, Instant now) {
        if (importDate == null || supplierId == null || createdBy == null) {
            throw new IllegalArgumentException("Thiếu thông tin ngày nhập, nhà cung cấp hoặc người tạo.");
        }
        ImportBatch b = new ImportBatch();
        b.importDate = importDate;
        b.supplierId = supplierId;
        b.note = note != null ? note.trim() : null;
        b.createdBy = createdBy;
        b.createdAt = now;
        return b;
    }

    public Long getBatchId() {
        return batchId;
    }

    public LocalDate getImportDate() {
        return importDate;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public String getNote() {
        return note;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
