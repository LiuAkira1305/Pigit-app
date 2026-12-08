package com.pigit.ledger.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "draft_ledgers")
public class DraftLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "draft_id")
    private Long draftId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "transaction_type", nullable = false, length = 20)
    private String transactionType;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DraftStatus status = DraftStatus.PENDING;

    @Column(name = "processed_by")
    private Long processedBy;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected DraftLedger() {
    }

    public DraftLedger(
            Long createdBy,
            Long customerId,
            String transactionType,
            Long amount,
            String note,
            LocalDate transactionDate
    ) {
        this.createdBy = createdBy;
        this.customerId = customerId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.note = note;
        this.transactionDate = transactionDate;
        this.status = DraftStatus.PENDING;
    }

    public void markProcessed(DraftStatus nextStatus, Long processedBy, String cancelReason) {
        this.status = nextStatus;
        this.processedBy = processedBy;
        this.processedAt = LocalDateTime.now(ZoneOffset.UTC);
        if (nextStatus == DraftStatus.CANCELLED) {
            this.cancelReason = cancelReason;
        }
    }

    public Long getDraftId() {
        return draftId;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public Long getAmount() {
        return amount;
    }

    public String getNote() {
        return note;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public DraftStatus getStatus() {
        return status;
    }
}
