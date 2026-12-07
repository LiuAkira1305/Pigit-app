package com.pigit.ledger.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LedgerAuditLogRepository {

    private final JdbcTemplate jdbc;

    public LedgerAuditLogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void logDraftAction(Long draftId, Long ledgerId, Long adminId, String action, Long oldAmount, Long newAmount, String note) {
        jdbc.update("""
                INSERT INTO ledger_audit_logs (draft_id, ledger_id, admin_id, action, old_amount, new_amount, note)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, draftId, ledgerId, adminId, action, oldAmount, newAmount, note);
    }

    public void logLedgerAction(Long ledgerId, Long adminId, String action, Long oldAmount, Long newAmount, String note) {
        jdbc.update("""
                INSERT INTO ledger_audit_logs (ledger_id, admin_id, action, old_amount, new_amount, note)
                VALUES (?, ?, ?, ?, ?, ?)
                """, ledgerId, adminId, action, oldAmount, newAmount, note);
    }

    public void logDirectEntry(Long ledgerId, Long adminId, long newAmount, String note) {
        jdbc.update("""
                INSERT INTO ledger_audit_logs (ledger_id, admin_id, action, new_amount, note)
                VALUES (?, ?, 'DIRECT_ENTRY', ?, ?)
                """, ledgerId, adminId, newAmount, note);
    }

    public void logManualDelivery(Long ledgerId, Long adminId, long newAmount, String note) {
        jdbc.update("""
                INSERT INTO ledger_audit_logs (ledger_id, admin_id, action, new_amount, note)
                VALUES (?, ?, 'MANUAL_DELIVERY_ENTRY', ?, ?)
                """, ledgerId, adminId, newAmount, note);
    }

    public void logCancelDraft(long draftId, Long adminId, long oldAmount, String reason) {
        jdbc.update("""
                INSERT INTO ledger_audit_logs (draft_id, admin_id, action, old_amount, new_amount, note)
                VALUES (?, ?, 'CANCEL', ?, 0, ?)
                """, draftId, adminId, oldAmount, reason);
    }
}