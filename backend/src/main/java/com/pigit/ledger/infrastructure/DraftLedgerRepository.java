package com.pigit.ledger.infrastructure;

import com.pigit.ledger.domain.DraftLedger;
import com.pigit.ledger.domain.DraftStatus;
import com.pigit.ledger.web.dto.response.DraftLedgerItemResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class DraftLedgerRepository {

    private final DraftLedgerJpaRepository jpaRepository;
    private final JdbcTemplate jdbc;

    public DraftLedgerRepository(DraftLedgerJpaRepository jpaRepository, JdbcTemplate jdbc) {
        this.jpaRepository = jpaRepository;
        this.jdbc = jdbc;
    }

    public Long insertPending(Long createdBy, Long customerId, String transactionType, long amount, String note, LocalDate transactionDate) {
        DraftLedger saved = jpaRepository.save(
                new DraftLedger(createdBy, customerId, transactionType, amount, note, transactionDate)
        );
        return saved.getDraftId();
    }

    public DraftLedger requirePending(long draftId) {
        DraftLedger draft = jpaRepository.findById(draftId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu nháp #" + draftId));
        if (!draft.getStatus().isPending()) {
            throw new IllegalStateException("Phiếu nháp này đã được xử lý và khóa.");
        }
        return draft;
    }

    public void markProcessed(DraftLedger draft, DraftStatus status, Long processedBy, String cancelReason) {
        draft.markProcessed(status, processedBy, cancelReason);
        jpaRepository.save(draft);
    }

    public List<DraftLedgerItemResponse> listDrafts() {
        return jdbc.query("""
                SELECT d.draft_id, d.customer_id, d.transaction_type, d.amount, d.note,
                       d.transaction_date, d.status, d.processed_at, d.cancel_reason, d.created_at,
                       d.created_by,
                       c.full_name AS customer_name, c.phone AS customer_phone,
                       c.address_text AS customer_address, c.credit_limit,
                       COALESCE(vb.current_debt, 0) AS current_debt,
                       u1.full_name AS created_by_name,
                       u2.full_name AS processed_by_name,
                       ml.ledger_id AS main_ledger_id
                FROM draft_ledgers d
                JOIN customers c ON c.customer_id = d.customer_id
                LEFT JOIN v_customer_balances vb ON vb.customer_id = d.customer_id
                JOIN users u1 ON u1.user_id = d.created_by
                LEFT JOIN users u2 ON u2.user_id = d.processed_by
                LEFT JOIN main_ledgers ml ON ml.draft_id = d.draft_id
                ORDER BY FIELD(d.status, 'PENDING', 'CONFIRMED', 'ADJUSTED', 'CANCELLED'), d.draft_id DESC
                """, (rs, rowNum) -> mapDraftItem(rs));
    }

    private DraftLedgerItemResponse mapDraftItem(ResultSet rs) throws SQLException {
        return new DraftLedgerItemResponse(
                rs.getLong("draft_id"),
                rs.getLong("customer_id"),
                rs.getString("transaction_type"),
                rs.getLong("amount"),
                rs.getString("note"),
                toLocalDate(rs.getDate("transaction_date")),
                rs.getString("status"),
                toLocalDateTime(rs.getTimestamp("processed_at")),
                rs.getString("cancel_reason"),
                toLocalDateTime(rs.getTimestamp("created_at")),
                rs.getLong("created_by"),
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                rs.getString("customer_address"),
                getNullableLong(rs, "credit_limit"),
                rs.getLong("current_debt"),
                rs.getString("created_by_name"),
                rs.getString("processed_by_name"),
                getNullableLong(rs, "main_ledger_id")
        );
    }

    private static Long getNullableLong(ResultSet rs, String col) throws SQLException {
        long val = rs.getLong(col);
        return rs.wasNull() ? null : val;
    }

    private static LocalDate toLocalDate(Date date) {
        return date != null ? date.toLocalDate() : null;
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
