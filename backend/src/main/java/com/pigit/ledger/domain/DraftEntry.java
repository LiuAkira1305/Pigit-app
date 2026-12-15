package com.pigit.ledger.domain;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Draft Ledger aggregate (Section 1.8.2).
 * Encapsulates the state machine: PENDING -> CONFIRMED | ADJUSTED | CANCELLED.
 * No public setters; transitions are enforced both here and by MySQL triggers.
 */
@Entity
@Table(name = "draft_ledgers")
public class DraftEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "draft_id")
    private Long draftId;

    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "note", length = 500)
    private String note;

    /** MANUAL (default) or COUNTER_SALE (bán tại quầy chờ Admin duyệt). */
    @Column(name = "draft_kind", nullable = false, length = 20)
    private String draftKind = "MANUAL";

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DraftStatus status = DraftStatus.PENDING;

    @Column(name = "processed_by")
    private Long processedBy;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DraftEntry() {
    }

    public static DraftEntry createPending(
            Long createdBy,
            Long customerId,
            TransactionType transactionType,
            long amount,
            String note,
            LocalDate transactionDate,
            Instant now
    ) {
        if (createdBy == null) {
            throw new IllegalArgumentException("Thiếu thông tin người lập phiếu nháp.");
        }
        if (customerId == null) {
            throw new IllegalArgumentException("Vui lòng chọn khách hàng.");
        }
        if (transactionType == null) {
            throw new IllegalArgumentException("Loại giao dịch không được để trống.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền giao dịch phải lớn hơn 0.");
        }
        if (transactionDate == null) {
            throw new IllegalArgumentException("Ngày giao dịch không được để trống.");
        }
        DraftEntry entry = new DraftEntry();
        entry.createdBy = createdBy;
        entry.customerId = customerId;
        entry.transactionType = transactionType;
        entry.amount = amount;
        entry.note = note != null ? note.trim() : null;
        entry.draftKind = "MANUAL";
        entry.transactionDate = transactionDate;
        entry.status = DraftStatus.PENDING;
        entry.createdAt = now;
        entry.updatedAt = now;
        return entry;
    }

    public static DraftEntry createPendingCounterSale(
            Long createdBy,
            Long customerId,
            long amount,
            String note,
            LocalDate transactionDate,
            Instant now
    ) {
        DraftEntry entry = createPending(
                createdBy, customerId, TransactionType.DEBT, amount, note, transactionDate, now
        );
        entry.draftKind = "COUNTER_SALE";
        return entry;
    }

    public boolean isCounterSale() {
        return "COUNTER_SALE".equals(draftKind);
    }

    public void editByOwner(
            Long actorUserId,
            Long customerId,
            TransactionType transactionType,
            long amount,
            String note,
            Instant now
    ) {
        requirePending();
        requireOwner(actorUserId);
        if (customerId == null) {
            throw new IllegalArgumentException("Vui lòng chọn khách hàng.");
        }
        if (transactionType == null) {
            throw new IllegalArgumentException("Loại giao dịch không được để trống.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền giao dịch phải lớn hơn 0.");
        }
        this.customerId = customerId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.note = note != null ? note.trim() : null;
        this.updatedAt = now;
    }

    public void ensureDeletableByOwner(Long actorUserId) {
        requirePending();
        requireOwner(actorUserId);
    }

    public void confirm(Long adminId, Instant now) {
        requirePending();
        requireAdmin(adminId);
        this.status = DraftStatus.CONFIRMED;
        this.processedBy = adminId;
        this.processedAt = now;
        this.updatedAt = now;
    }

    /**
     * Marks draft as ADJUSTED while preserving the original staff-entered {@code amount}.
     * The adjusted final amount is recorded in {@code main_ledgers} and {@code ledger_audit_logs}.
     */
    public void adjust(Long adminId, long newAmount, Instant now) {
        requirePending();
        requireAdmin(adminId);
        if (newAmount <= 0) {
            throw new IllegalArgumentException("Số tiền chốt sổ phải lớn hơn 0.");
        }
        this.status = DraftStatus.ADJUSTED;
        this.processedBy = adminId;
        this.processedAt = now;
        this.updatedAt = now;
    }

    public void cancel(Long adminId, String reason, Instant now) {
        requirePending();
        requireAdmin(adminId);
        this.status = DraftStatus.CANCELLED;
        this.processedBy = adminId;
        this.processedAt = now;
        this.cancelReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Hủy phiếu nháp";
        this.updatedAt = now;
    }

    private void requirePending() {
        if (!status.isPending()) {
            throw BusinessException.conflict(
                    ErrorCode.DRAFT_ALREADY_PROCESSED,
                    "Phiếu nháp #" + draftId + " đã được xử lý và khóa vĩnh viễn."
            );
        }
    }

    private void requireOwner(Long actorUserId) {
        if (actorUserId == null || !createdBy.equals(actorUserId)) {
            throw BusinessException.forbidden("Bạn chỉ có thể sửa hoặc xóa phiếu nháp do chính mình tạo.");
        }
    }

    private static void requireAdmin(Long adminId) {
        if (adminId == null) {
            throw new IllegalArgumentException("Thiếu thông tin Admin xử lý phiếu nháp.");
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

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public long getAmount() {
        return amount;
    }

    public String getNote() {
        return note;
    }

    public String getDraftKind() {
        return draftKind;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public DraftStatus getStatus() {
        return status;
    }

    public Long getProcessedBy() {
        return processedBy;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
