package com.pigit.ledger.application;

import com.pigit.reporting.ReportingApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LedgerQueryService {

    private final JdbcTemplate jdbc;
    private final ReportingApi reportingApi;

    public LedgerQueryService(JdbcTemplate jdbc, ReportingApi reportingApi) {
        this.jdbc = jdbc;
        this.reportingApi = reportingApi;
    }

    public Map<String, Object> listLedgersWithSummary() {
        List<Map<String, Object>> entries = jdbc.queryForList("""
                SELECT l.ledger_id, l.customer_id, l.transaction_type, l.amount, l.source_type,
                       l.draft_id, l.order_id, l.adjusts_ledger_id, l.note, l.transaction_date, l.created_at,
                       c.full_name AS customer_name, c.phone AS customer_phone, c.address_text AS customer_address,
                       u.full_name AS creator_name
                FROM main_ledgers l
                JOIN customers c ON c.customer_id = l.customer_id
                LEFT JOIN users u ON u.user_id = l.created_by
                ORDER BY l.ledger_id DESC
                LIMIT 200
                """);

        Long totalDebt = jdbc.queryForObject("SELECT COALESCE(SUM(current_debt), 0) FROM v_customer_balances", Long.class);
        Long totalDebit = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'DEBT'", Long.class);
        Long totalPaid = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'PAYMENT' AND source_type <> 'ADMIN_ADJUSTMENT'",
                Long.class);
        Long adjustCount = jdbc.queryForObject("SELECT COUNT(*) FROM main_ledgers WHERE source_type = 'ADMIN_ADJUSTMENT'", Long.class);
        Long customerCount = jdbc.queryForObject("SELECT COUNT(*) FROM customers WHERE is_active = TRUE", Long.class);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalDebt", totalDebt);
        summary.put("totalDebit", totalDebit);
        summary.put("totalPaid", totalPaid);
        summary.put("adjustCount", adjustCount);
        summary.put("customerCount", customerCount);

        return Map.of("summary", summary, "entries", entries);
    }

    public List<Map<String, Object>> auditLogs() {
        return jdbc.queryForList("""
                SELECT a.log_id, a.draft_id, a.ledger_id, a.action, a.old_amount, a.new_amount, a.note, a.action_time,
                       u.full_name AS admin_name
                FROM ledger_audit_logs a
                JOIN users u ON u.user_id = a.admin_id
                ORDER BY a.log_id DESC
                LIMIT 50
                """);
    }

    public List<Map<String, Object>> listDrafts() {
        return jdbc.queryForList("""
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
                """);
    }

    public Map<String, Object> debtAndFinance() {
        return Map.of(
                "agingDebts", reportingApi.debtAging(),
                "farmProfit", reportingApi.farmProfit()
        );
    }
}