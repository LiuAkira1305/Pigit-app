package com.pigit.ledger.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class MainLedgerRepository {

    private final JdbcTemplate jdbc;

    public MainLedgerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Package-private insert: only {@link com.pigit.ledger.application.LedgerPostingService} should call this.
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

    public List<Map<String, Object>> findById(long ledgerId) {
        return jdbc.queryForList("SELECT customer_id, amount FROM main_ledgers WHERE ledger_id = ?", ledgerId);
    }

    public int countByOrderId(long orderId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM main_ledgers WHERE order_id = ?", Integer.class, orderId);
        return count != null ? count : 0;
    }
}