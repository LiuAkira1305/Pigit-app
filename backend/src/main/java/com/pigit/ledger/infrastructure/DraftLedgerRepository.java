package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.DraftStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class DraftLedgerRepository {

    private final JdbcTemplate jdbc;

    public DraftLedgerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Long insertPending(Long createdBy, Long customerId, String transactionType, long amount, String note, LocalDate transactionDate) {
        jdbc.update("""
                INSERT INTO draft_ledgers (created_by, customer_id, transaction_type, amount, note, transaction_date, status)
                VALUES (?, ?, ?, ?, ?, ?, 'PENDING')
                """, createdBy, customerId, transactionType, amount, note, transactionDate);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Map<String, Object> requirePending(long draftId) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM draft_ledgers WHERE draft_id = ?", draftId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy phiếu nháp #" + draftId);
        }
        Map<String, Object> draft = rows.get(0);
        if (!DraftStatus.PENDING.name().equals(draft.get("status"))) {
            throw new IllegalStateException("Phiếu nháp này đã được xử lý và khóa.");
        }
        return draft;
    }

    public void markProcessed(long draftId, DraftStatus status, Long processedBy, String cancelReason) {
        if (status == DraftStatus.CANCELLED) {
            jdbc.update("""
                    UPDATE draft_ledgers SET status = ?, cancel_reason = ?, processed_by = ?, processed_at = UTC_TIMESTAMP()
                    WHERE draft_id = ?
                    """, status.name(), cancelReason, processedBy, draftId);
        } else {
            jdbc.update("""
                    UPDATE draft_ledgers SET status = ?, processed_by = ?, processed_at = UTC_TIMESTAMP() WHERE draft_id = ?
                    """, status.name(), processedBy, draftId);
        }
    }
}