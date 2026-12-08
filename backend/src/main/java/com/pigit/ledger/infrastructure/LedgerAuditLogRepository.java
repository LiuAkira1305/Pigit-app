package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.LedgerAuditLog;
import com.pigit.ledger.web.dto.response.LedgerAuditLogResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class LedgerAuditLogRepository {

    private final LedgerAuditLogJpaRepository jpaRepository;
    private final JdbcTemplate jdbc;

    public LedgerAuditLogRepository(LedgerAuditLogJpaRepository jpaRepository, JdbcTemplate jdbc) {
        this.jpaRepository = jpaRepository;
        this.jdbc = jdbc;
    }

    public void logDraftAction(Long draftId, Long ledgerId, Long adminId, String action, Long oldAmount, Long newAmount, String note) {
        jpaRepository.save(new LedgerAuditLog(draftId, ledgerId, adminId, action, oldAmount, newAmount, note));
    }

    public void logLedgerAction(Long ledgerId, Long adminId, String action, Long oldAmount, Long newAmount, String note) {
        jpaRepository.save(new LedgerAuditLog(null, ledgerId, adminId, action, oldAmount, newAmount, note));
    }

    public void logDirectEntry(Long ledgerId, Long adminId, long newAmount, String note) {
        jpaRepository.save(new LedgerAuditLog(null, ledgerId, adminId, "DIRECT_ENTRY", null, newAmount, note));
    }

    public void logManualDelivery(Long ledgerId, Long adminId, long newAmount, String note) {
        jpaRepository.save(new LedgerAuditLog(null, ledgerId, adminId, "MANUAL_DELIVERY_ENTRY", null, newAmount, note));
    }

    public void logCancelDraft(long draftId, Long adminId, long oldAmount, String reason) {
        jpaRepository.save(new LedgerAuditLog(draftId, null, adminId, "CANCEL", oldAmount, 0L, reason));
    }

    public List<LedgerAuditLogResponse> listRecentLogs() {
        return jdbc.query("""
                SELECT a.log_id, a.draft_id, a.ledger_id, a.action, a.old_amount, a.new_amount, a.note, a.action_time,
                       u.full_name AS admin_name
                FROM ledger_audit_logs a
                JOIN users u ON u.user_id = a.admin_id
                ORDER BY a.log_id DESC
                LIMIT 50
                """, (rs, rowNum) -> mapAuditLog(rs));
    }

    private LedgerAuditLogResponse mapAuditLog(ResultSet rs) throws SQLException {
        Timestamp actionTime = rs.getTimestamp("action_time");
        LocalDateTime time = actionTime != null ? actionTime.toLocalDateTime() : null;
        return new LedgerAuditLogResponse(
                rs.getLong("log_id"),
                getNullableLong(rs, "draft_id"),
                getNullableLong(rs, "ledger_id"),
                rs.getString("action"),
                getNullableLong(rs, "old_amount"),
                getNullableLong(rs, "new_amount"),
                rs.getString("note"),
                time,
                rs.getString("admin_name")
        );
    }

    private static Long getNullableLong(ResultSet rs, String col) throws SQLException {
        long val = rs.getLong(col);
        return rs.wasNull() ? null : val;
    }
}
