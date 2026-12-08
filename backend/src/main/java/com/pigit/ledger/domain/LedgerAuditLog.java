package com.pigit.ledger.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "ledger_audit_logs")
public class LedgerAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @Column(name = "draft_id")
    private Long draftId;

    @Column(name = "ledger_id")
    private Long ledgerId;

    @Column(name = "admin_id", nullable = false)
    private Long adminId;

    @Column(name = "action", nullable = false, length = 30)
    private String action;

    @Column(name = "old_amount")
    private Long oldAmount;

    @Column(name = "new_amount")
    private Long newAmount;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "action_time", insertable = false, updatable = false)
    private LocalDateTime actionTime;

    protected LedgerAuditLog() {
    }

    public LedgerAuditLog(
            Long draftId,
            Long ledgerId,
            Long adminId,
            String action,
            Long oldAmount,
            Long newAmount,
            String note
    ) {
        this.draftId = draftId;
        this.ledgerId = ledgerId;
        this.adminId = adminId;
        this.action = action;
        this.oldAmount = oldAmount;
        this.newAmount = newAmount;
        this.note = note;
    }

    public Long getLogId() {
        return logId;
    }
}
