package com.pigit.ledger.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Append-only audit log for Admin actions on draft_ledgers and main_ledgers.
 */
@Entity
@Table(name = "ledger_audit_logs")
public class LedgerAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @Column(name = "draft_id", updatable = false)
    private Long draftId;

    @Column(name = "ledger_id", updatable = false)
    private Long ledgerId;

    @Column(name = "admin_id", nullable = false, updatable = false)
    private Long adminId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, updatable = false, length = 30)
    private LedgerAuditAction action;

    @Column(name = "old_amount", updatable = false)
    private Long oldAmount;

    @Column(name = "new_amount", updatable = false)
    private Long newAmount;

    @Column(name = "note", updatable = false, length = 500)
    private String note;

    @Column(name = "action_time", nullable = false, updatable = false)
    private Instant actionTime;

    protected LedgerAuditLog() {
    }

    public static LedgerAuditLog forDraftAction(
            Long draftId,
            Long ledgerId,
            Long adminId,
            LedgerAuditAction action,
            Long oldAmount,
            Long newAmount,
            String note,
            Instant now
    ) {
        return create(draftId, ledgerId, adminId, action, oldAmount, newAmount, note, now);
    }

    public static LedgerAuditLog forCancelDraft(
            Long draftId,
            Long adminId,
            long oldAmount,
            String reason,
            Instant now
    ) {
        return create(draftId, null, adminId, LedgerAuditAction.CANCEL, oldAmount, 0L, reason, now);
    }

    public static LedgerAuditLog forLedgerAction(
            Long ledgerId,
            Long adminId,
            LedgerAuditAction action,
            Long oldAmount,
            Long newAmount,
            String note,
            Instant now
    ) {
        return create(null, ledgerId, adminId, action, oldAmount, newAmount, note, now);
    }

    private static LedgerAuditLog create(
            Long draftId,
            Long ledgerId,
            Long adminId,
            LedgerAuditAction action,
            Long oldAmount,
            Long newAmount,
            String note,
            Instant now
    ) {
        if (draftId == null && ledgerId == null) {
            throw new IllegalArgumentException("LedgerAuditLog phải tham chiếu ít nhất draftId hoặc ledgerId.");
        }
        LedgerAuditLog log = new LedgerAuditLog();
        log.draftId = draftId;
        log.ledgerId = ledgerId;
        log.adminId = adminId;
        log.action = action;
        log.oldAmount = oldAmount;
        log.newAmount = newAmount;
        log.note = note;
        log.actionTime = now;
        return log;
    }

    public Long getLogId() {
        return logId;
    }

    public Long getDraftId() {
        return draftId;
    }

    public Long getLedgerId() {
        return ledgerId;
    }

    public Long getAdminId() {
        return adminId;
    }

    public LedgerAuditAction getAction() {
        return action;
    }

    public Long getOldAmount() {
        return oldAmount;
    }

    public Long getNewAmount() {
        return newAmount;
    }

    public String getNote() {
        return note;
    }

    public Instant getActionTime() {
        return actionTime;
    }
}
