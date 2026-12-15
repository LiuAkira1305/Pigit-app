package com.pigit.ledger.infrastructure;

import com.pigit.ledger.LedgerApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only queries over {@code main_ledgers} and {@code v_customer_balances} (no cross-module joins).
 */
@Repository
public class LedgerReadRepository {

    private static final RowMapper<LedgerApi.LedgerHistoryEntry> HISTORY_MAPPER = (rs, rowNum) ->
            new LedgerApi.LedgerHistoryEntry(
                    rs.getLong("ledger_id"),
                    rs.getLong("customer_id"),
                    rs.getString("transaction_type"),
                    rs.getLong("amount"),
                    rs.getString("note"),
                    toLocalDate(rs.getDate("transaction_date")),
                    rs.getObject("created_by") != null ? rs.getLong("created_by") : null
            );

    private final JdbcTemplate jdbc;

    public LedgerReadRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<LedgerApi.CustomerBalance> findCustomerBalance(Long customerId) {
        List<LedgerApi.CustomerBalance> rows = jdbc.query("""
                        SELECT customer_id, current_debt, total_paid
                        FROM v_customer_balances
                        WHERE customer_id = ?
                        """,
                (rs, rowNum) -> new LedgerApi.CustomerBalance(
                        rs.getLong("customer_id"),
                        rs.getLong("current_debt"),
                        rs.getLong("total_paid")
                ),
                customerId);
        return rows.stream().findFirst();
    }

    public Map<Long, LedgerApi.CustomerBalance> findBalancesForCustomers(Collection<Long> customerIds) {
        if (customerIds == null || customerIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", customerIds.stream().map(id -> "?").toList());
        List<LedgerApi.CustomerBalance> rows = jdbc.query(
                """
                        SELECT customer_id, current_debt, total_paid
                        FROM v_customer_balances
                        WHERE customer_id IN (%s)
                        """.formatted(placeholders),
                (rs, rowNum) -> new LedgerApi.CustomerBalance(
                        rs.getLong("customer_id"),
                        rs.getLong("current_debt"),
                        rs.getLong("total_paid")
                ),
                customerIds.toArray()
        );
        Map<Long, LedgerApi.CustomerBalance> map = new HashMap<>();
        for (LedgerApi.CustomerBalance balance : rows) {
            map.put(balance.customerId(), balance);
        }
        return map;
    }

    public List<LedgerApi.LedgerHistoryEntry> listCustomerLedgerHistory(Long customerId) {
        return jdbc.query("""
                        SELECT ledger_id, customer_id, transaction_type, amount, note, transaction_date, created_by
                        FROM main_ledgers
                        WHERE customer_id = ?
                        ORDER BY ledger_id DESC
                        """,
                HISTORY_MAPPER,
                customerId);
    }

    public List<LedgerApi.LedgerHistoryEntry> listCustomerRepayments(Long customerId) {
        return jdbc.query("""
                        SELECT ledger_id, customer_id, transaction_type, amount, note, transaction_date, created_by
                        FROM main_ledgers
                        WHERE customer_id = ? AND transaction_type = 'PAYMENT'
                        ORDER BY ledger_id DESC
                        """,
                HISTORY_MAPPER,
                customerId);
    }

    public long sumDebtPurchases(Long customerId) {
        Long total = jdbc.queryForObject("""
                        SELECT COALESCE(SUM(amount), 0)
                        FROM main_ledgers
                        WHERE customer_id = ? AND transaction_type = 'DEBT'
                        """,
                Long.class,
                customerId);
        return total != null ? total : 0L;
    }

    public long sumTotalDebt() {
        Long total = jdbc.queryForObject(
                "SELECT COALESCE(SUM(current_debt), 0) FROM v_customer_balances",
                Long.class
        );
        return total != null ? total : 0L;
    }

    public long sumTotalDebit() {
        Long total = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'DEBT'",
                Long.class
        );
        return total != null ? total : 0L;
    }

    public long sumTotalPaidExcludingAdjustments() {
        Long total = jdbc.queryForObject("""
                        SELECT COALESCE(SUM(amount), 0)
                        FROM main_ledgers
                        WHERE transaction_type = 'PAYMENT' AND source_type <> 'ADMIN_ADJUSTMENT'
                        """,
                Long.class
        );
        return total != null ? total : 0L;
    }

    public long countAdjustments() {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM main_ledgers WHERE source_type = 'ADMIN_ADJUSTMENT'",
                Long.class
        );
        return count != null ? count : 0L;
    }

    private static LocalDate toLocalDate(Date sqlDate) {
        return sqlDate != null ? sqlDate.toLocalDate() : null;
    }
}