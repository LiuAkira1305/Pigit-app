package com.pigit.ledger.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Immutable Main Ledger entry (Constraint C1 & C2 — Defense Layer 1).
 * Has NO setters; can only be instantiated through the 5 factory methods
 * corresponding to the 5 {@link LedgerSourceType} values in Architecture Table 7.
 */
@Entity
@Table(name = "main_ledgers")
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ledger_id")
    private Long ledgerId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, updatable = false, length = 20)
    private TransactionType transactionType;

    @Column(name = "amount", nullable = false, updatable = false)
    private long amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, updatable = false, length = 30)
    private LedgerSourceType sourceType;

    @Column(name = "draft_id", unique = true, updatable = false)
    private Long draftId;

    @Column(name = "order_id", unique = true, updatable = false)
    private Long orderId;

    @Column(name = "adjusts_ledger_id", updatable = false)
    private Long adjustsLedgerId;

    @Column(name = "note", updatable = false, length = 500)
    private String note;

    @Column(name = "created_by", updatable = false)
    private Long createdBy;

    @Column(name = "transaction_date", nullable = false, updatable = false)
    private LocalDate transactionDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LedgerEntry() {
    }

    /** Source A: Admin approves (confirms or adjusts) a Draft Ledger entry. */
    public static LedgerEntry fromDraftApproved(
            Long customerId,
            TransactionType transactionType,
            long amount,
            Long draftId,
            String note,
            Long adminId,
            LocalDate transactionDate,
            Instant now
    ) {
        requireCommon(customerId, transactionType, amount, transactionDate);
        if (draftId == null) {
            throw new IllegalArgumentException("DRAFT_APPROVED bắt buộc phải có draftId.");
        }
        if (adminId == null) {
            throw new IllegalArgumentException("DRAFT_APPROVED bắt buộc phải có adminId.");
        }
        return create(customerId, transactionType, amount, LedgerSourceType.DRAFT_APPROVED,
                draftId, null, null, note, adminId, transactionDate, now);
    }

    /** Source B: System posts debt automatically when Shipper confirms full delivery. */
    public static LedgerEntry fromDeliverySuccess(
            Long customerId,
            Long orderId,
            long amount,
            String note,
            LocalDate transactionDate,
            Instant now
    ) {
        requireCommon(customerId, TransactionType.DEBT, amount, transactionDate);
        if (orderId == null) {
            throw new IllegalArgumentException("DELIVERY_SUCCESS bắt buộc phải có orderId.");
        }
        return create(customerId, TransactionType.DEBT, amount, LedgerSourceType.DELIVERY_SUCCESS,
                null, orderId, null, note, null, transactionDate, now);
    }

    /** Exception handled by Admin: actual delivered quantity on mismatch order. */
    public static LedgerEntry fromDeliveryMismatchManual(
            Long customerId,
            Long orderId,
            long amount,
            String note,
            Long adminId,
            LocalDate transactionDate,
            Instant now
    ) {
        requireCommon(customerId, TransactionType.DEBT, amount, transactionDate);
        if (orderId == null) {
            throw new IllegalArgumentException("DELIVERY_MISMATCH_MANUAL bắt buộc phải có orderId.");
        }
        if (adminId == null) {
            throw new IllegalArgumentException("DELIVERY_MISMATCH_MANUAL bắt buộc phải có adminId.");
        }
        return create(customerId, TransactionType.DEBT, amount, LedgerSourceType.DELIVERY_MISMATCH_MANUAL,
                null, orderId, null, note, adminId, transactionDate, now);
    }

    /** Direct Admin operation: Admin records debt or payment directly. */
    public static LedgerEntry fromAdminDirect(
            Long customerId,
            TransactionType transactionType,
            long amount,
            String note,
            Long adminId,
            LocalDate transactionDate,
            Instant now
    ) {
        requireCommon(customerId, transactionType, amount, transactionDate);
        if (adminId == null) {
            throw new IllegalArgumentException("ADMIN_DIRECT bắt buộc phải có adminId.");
        }
        return create(customerId, transactionType, amount, LedgerSourceType.ADMIN_DIRECT,
                null, null, null, note, adminId, transactionDate, now);
    }

    /** Referenced adjustment entry: Admin corrects an earlier Main Ledger entry (C2). */
    public static LedgerEntry fromAdminAdjustment(
            Long customerId,
            TransactionType transactionType,
            long amount,
            Long adjustsLedgerId,
            String note,
            Long adminId,
            LocalDate transactionDate,
            Instant now
    ) {
        requireCommon(customerId, transactionType, amount, transactionDate);
        if (adjustsLedgerId == null) {
            throw new IllegalArgumentException("ADMIN_ADJUSTMENT bắt buộc phải tham chiếu adjustsLedgerId.");
        }
        if (adminId == null) {
            throw new IllegalArgumentException("ADMIN_ADJUSTMENT bắt buộc phải có adminId.");
        }
        return create(customerId, transactionType, amount, LedgerSourceType.ADMIN_ADJUSTMENT,
                null, null, adjustsLedgerId, note, adminId, transactionDate, now);
    }

    private static void requireCommon(
            Long customerId,
            TransactionType transactionType,
            long amount,
            LocalDate transactionDate
    ) {
        if (customerId == null) {
            throw new IllegalArgumentException("customerId không được để trống.");
        }
        if (transactionType == null) {
            throw new IllegalArgumentException("transactionType không được để trống.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền bút toán Sổ chính phải lớn hơn 0.");
        }
        if (transactionDate == null) {
            throw new IllegalArgumentException("transactionDate không được để trống.");
        }
    }

    private static LedgerEntry create(
            Long customerId,
            TransactionType transactionType,
            long amount,
            LedgerSourceType sourceType,
            Long draftId,
            Long orderId,
            Long adjustsLedgerId,
            String note,
            Long createdBy,
            LocalDate transactionDate,
            Instant now
    ) {
        LedgerEntry entry = new LedgerEntry();
        entry.customerId = customerId;
        entry.transactionType = transactionType;
        entry.amount = amount;
        entry.sourceType = sourceType;
        entry.draftId = draftId;
        entry.orderId = orderId;
        entry.adjustsLedgerId = adjustsLedgerId;
        entry.note = note;
        entry.createdBy = createdBy;
        entry.transactionDate = transactionDate;
        entry.createdAt = now;
        return entry;
    }

    public Long getLedgerId() {
        return ledgerId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public long getAmount() {
        return amount;
    }

    public LedgerSourceType getSourceType() {
        return sourceType;
    }

    public Long getDraftId() {
        return draftId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getAdjustsLedgerId() {
        return adjustsLedgerId;
    }

    public String getNote() {
        return note;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
