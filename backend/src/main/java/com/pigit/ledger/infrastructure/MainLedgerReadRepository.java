package com.pigit.ledger.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only lookup repository for {@code main_ledgers} (no INSERT/UPDATE/DELETE).
 */
@Repository
public class MainLedgerReadRepository {

    private final JdbcTemplate jdbc;

    public MainLedgerReadRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Map<String, Object>> findSummaryById(long ledgerId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT ledger_id, customer_id, transaction_type, amount, source_type FROM main_ledgers WHERE ledger_id = ?",
                ledgerId
        );
        return rows.stream().findFirst();
    }

    public boolean existsByOrderId(long orderId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM main_ledgers WHERE order_id = ?",
                Integer.class,
                orderId
        );
        return count != null && count > 0;
    }
}
