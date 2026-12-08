package com.pigit.ledger.infrastructure;

import com.pigit.ledger.web.dto.response.LedgerSummaryResponse;
import com.pigit.ledger.web.dto.response.MainLedgerEntryResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MainLedgerRepository {

    public record MainLedgerLookup(Long ledgerId, Long customerId, Long amount) {
    }

    private final JdbcTemplate jdbc;

    public MainLedgerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Append-only insert: only {@link com.pigit.ledger.application.LedgerPostingService} should call this.
     */
    public Long insert(
            Long customerId,
            String transactionType,
            long amount,
            String sourceType,
            Long draftId,
            Long orderId,
            Long adjustsLedgerId,
            String note,
            Long createdBy,
            LocalDate transactionDate
    ) {
        jdbc.update("""
                INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, draft_id, order_id,
                                          adjusts_ledger_id, note, created_by, transaction_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, customerId, transactionType, amount, sourceType, draftId, orderId, adjustsLedgerId, note, createdBy,
                transactionDate);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Optional<MainLedgerLookup> findLookupById(long ledgerId) {
        List<MainLedgerLookup> rows = jdbc.query(
                "SELECT ledger_id, customer_id, amount FROM main_ledgers WHERE ledger_id = ?",
                (rs, rowNum) -> new MainLedgerLookup(
                        rs.getLong("ledger_id"),
                        rs.getLong("customer_id"),
                        rs.getLong("amount")
                ),
                ledgerId
        );
        return rows.stream().findFirst();
    }

    public int countByOrderId(long orderId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM main_ledgers WHERE order_id = ?", Integer.class, orderId);
        return count != null ? count : 0;
    }

    public List<MainLedgerEntryResponse> listRecentEntries() {
        return jdbc.query("""
                SELECT l.ledger_id, l.customer_id, l.transaction_type, l.amount, l.source_type,
                       l.draft_id, l.order_id, l.adjusts_ledger_id, l.note, l.transaction_date, l.created_at,
                       c.full_name AS customer_name, c.phone AS customer_phone, c.address_text AS customer_address,
                       u.full_name AS creator_name
                FROM main_ledgers l
                JOIN customers c ON c.customer_id = l.customer_id
                LEFT JOIN users u ON u.user_id = l.created_by
                ORDER BY l.ledger_id DESC
                LIMIT 200
                """, (rs, rowNum) -> mapMainLedgerEntry(rs));
    }

    public LedgerSummaryResponse getSummary() {
        Long totalDebt = jdbc.queryForObject("SELECT COALESCE(SUM(current_debt), 0) FROM v_customer_balances", Long.class);
        Long totalDebit = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'DEBT'", Long.class);
        Long totalPaid = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'PAYMENT' AND source_type <> 'ADMIN_ADJUSTMENT'",
                Long.class);
        Long adjustCount = jdbc.queryForObject("SELECT COUNT(*) FROM main_ledgers WHERE source_type = 'ADMIN_ADJUSTMENT'", Long.class);
        Long customerCount = jdbc.queryForObject("SELECT COUNT(*) FROM customers WHERE is_active = TRUE", Long.class);

        return new LedgerSummaryResponse(
                totalDebt != null ? totalDebt : 0L,
                totalDebit != null ? totalDebit : 0L,
                totalPaid != null ? totalPaid : 0L,
                adjustCount != null ? adjustCount : 0L,
                customerCount != null ? customerCount : 0L
        );
    }

    private MainLedgerEntryResponse mapMainLedgerEntry(ResultSet rs) throws SQLException {
        return new MainLedgerEntryResponse(
                rs.getLong("ledger_id"),
                rs.getLong("customer_id"),
                rs.getString("transaction_type"),
                rs.getLong("amount"),
                rs.getString("source_type"),
                getNullableLong(rs, "draft_id"),
                getNullableLong(rs, "order_id"),
                getNullableLong(rs, "adjusts_ledger_id"),
                rs.getString("note"),
                toLocalDate(rs.getDate("transaction_date")),
                toLocalDateTime(rs.getTimestamp("created_at")),
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                rs.getString("customer_address"),
                rs.getString("creator_name")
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
