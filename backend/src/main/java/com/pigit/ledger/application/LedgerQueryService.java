package com.pigit.ledger.application;

import com.pigit.customer.CustomerApi;
import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.reporting.ReportingApi;
import com.pigit.ledger.web.dto.LedgerDtos.*;
import com.pigit.shared.time.DualDate;
import com.pigit.shared.time.VietnameseLunarCalendarService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ledger query service — queries only ledger-owned tables, then enriches via CustomerApi / IdentityApi.
 */
@Service
public class LedgerQueryService {

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_PAGE_SIZE = 200;

    private final JdbcTemplate jdbc;
    private final ReportingApi reportingApi;
    private final LedgerApi ledgerApi;
    private final CustomerApi customerApi;
    private final IdentityApi identityApi;
    private final VietnameseLunarCalendarService lunarCalendarService;

    public LedgerQueryService(
            JdbcTemplate jdbc,
            ReportingApi reportingApi,
            LedgerApi ledgerApi,
            CustomerApi customerApi,
            IdentityApi identityApi,
            VietnameseLunarCalendarService lunarCalendarService
    ) {
        this.jdbc = jdbc;
        this.reportingApi = reportingApi;
        this.ledgerApi = ledgerApi;
        this.customerApi = customerApi;
        this.identityApi = identityApi;
        this.lunarCalendarService = lunarCalendarService;
    }

    public LedgerListResponse listLedgersWithSummary(Long beforeId, Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_PAGE_SIZE : Math.min(Math.max(requestedLimit, 1), MAX_PAGE_SIZE);
        int fetchLimit = limit + 1;

        List<Map<String, Object>> rows = beforeId == null
                ? jdbc.queryForList("""
                        SELECT l.ledger_id, l.customer_id, l.transaction_type, l.amount, l.source_type,
                               l.draft_id, l.order_id, l.adjusts_ledger_id, l.note, l.transaction_date, l.created_at,
                               l.created_by
                        FROM main_ledgers l
                        ORDER BY l.ledger_id DESC
                        LIMIT ?
                        """, fetchLimit)
                : jdbc.queryForList("""
                        SELECT l.ledger_id, l.customer_id, l.transaction_type, l.amount, l.source_type,
                               l.draft_id, l.order_id, l.adjusts_ledger_id, l.note, l.transaction_date, l.created_at,
                               l.created_by
                        FROM main_ledgers l
                        WHERE l.ledger_id < ?
                        ORDER BY l.ledger_id DESC
                        LIMIT ?
                        """, beforeId, fetchLimit);

        boolean hasMore = rows.size() > limit;
        List<Map<String, Object>> entries = hasMore ? rows.subList(0, limit) : rows;

        Set<Long> customerIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        for (Map<String, Object> row : entries) {
            customerIds.add(((Number) row.get("customer_id")).longValue());
            if (row.get("created_by") != null) {
                userIds.add(((Number) row.get("created_by")).longValue());
            }
        }
        Map<Long, CustomerApi.CustomerView> customers = new LinkedHashMap<>();
        for (Long cid : customerIds) {
            customerApi.findById(cid).ifPresent(c -> customers.put(cid, c));
        }
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);

        for (Map<String, Object> row : entries) {
            Long cid = ((Number) row.get("customer_id")).longValue();
            CustomerApi.CustomerView c = customers.get(cid);
            if (c != null) {
                row.put("customer_name", c.fullName());
                row.put("customer_phone", c.phone());
                row.put("customer_address", c.address());
            }
            if (row.get("created_by") != null) {
                IdentityApi.UserView u = users.get(((Number) row.get("created_by")).longValue());
                if (u != null) {
                    row.put("creator_name", u.fullName());
                }
            }
            attachDualDate(row, "transaction_date", "transaction_dual_date");
        }

        Long nextCursor = hasMore && !entries.isEmpty()
                ? ((Number) entries.get(entries.size() - 1).get("ledger_id")).longValue()
                : null;

        LedgerSummaryResponse summary = new LedgerSummaryResponse(
                ledgerApi.sumTotalDebt(),
                ledgerApi.sumTotalDebit(),
                ledgerApi.sumTotalPaidExcludingAdjustments(),
                ledgerApi.countAdjustments(),
                customerApi.countActive()
        );

        List<LedgerEntryResponse> typedEntries = entries.stream().map(LedgerEntryResponse::fromMap).toList();
        return new LedgerListResponse(summary, typedEntries, hasMore, nextCursor, limit);
    }

    public List<LedgerAuditLogResponse> auditLogs() {
        List<Map<String, Object>> logs = jdbc.queryForList("""
                SELECT a.log_id, a.draft_id, a.ledger_id, a.action, a.old_amount, a.new_amount, a.note, a.action_time,
                       a.admin_id
                FROM ledger_audit_logs a
                ORDER BY a.log_id DESC
                LIMIT 50
                """);
        Set<Long> adminIds = new HashSet<>();
        for (Map<String, Object> row : logs) {
            if (row.get("admin_id") != null) {
                adminIds.add(((Number) row.get("admin_id")).longValue());
            }
        }
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(adminIds);
        for (Map<String, Object> row : logs) {
            if (row.get("admin_id") != null) {
                IdentityApi.UserView u = users.get(((Number) row.get("admin_id")).longValue());
                if (u != null) {
                    row.put("admin_name", u.fullName());
                }
            }
        }
        return logs.stream().map(LedgerAuditLogResponse::fromMap).toList();
    }

    public List<DraftLedgerResponse> listDrafts() {
        List<Map<String, Object>> drafts = jdbc.queryForList("""
                SELECT d.draft_id, d.customer_id, d.transaction_type, d.amount, d.note,
                       d.draft_kind, d.transaction_date, d.status, d.processed_at, d.cancel_reason, d.created_at,
                       d.created_by, d.processed_by,
                       (SELECT ml.ledger_id FROM main_ledgers ml WHERE ml.draft_id = d.draft_id LIMIT 1) AS main_ledger_id,
                       (SELECT dcs.cash_amount FROM draft_counter_sales dcs WHERE dcs.draft_id = d.draft_id) AS cash_amount
                FROM draft_ledgers d
                ORDER BY FIELD(d.status, 'PENDING', 'CONFIRMED', 'ADJUSTED', 'CANCELLED'), d.draft_id DESC
                """);

        Set<Long> customerIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        for (Map<String, Object> row : drafts) {
            customerIds.add(((Number) row.get("customer_id")).longValue());
            if (row.get("created_by") != null) {
                userIds.add(((Number) row.get("created_by")).longValue());
            }
            if (row.get("processed_by") != null) {
                userIds.add(((Number) row.get("processed_by")).longValue());
            }
        }
        Map<Long, CustomerApi.CustomerView> customers = new LinkedHashMap<>();
        for (Long cid : customerIds) {
            customerApi.findById(cid).ifPresent(c -> customers.put(cid, c));
        }
        Map<Long, LedgerApi.CustomerBalance> balances = ledgerApi.getBalancesForCustomers(customerIds);
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);

        for (Map<String, Object> row : drafts) {
            Long cid = ((Number) row.get("customer_id")).longValue();
            CustomerApi.CustomerView c = customers.get(cid);
            if (c != null) {
                row.put("customer_name", c.fullName());
                row.put("customer_phone", c.phone());
                row.put("customer_address", c.address());
            }
            LedgerApi.CustomerBalance bal = balances.get(cid);
            row.put("current_debt", bal != null ? bal.currentDebt() : 0L);
            boolean counterSale = "COUNTER_SALE".equals(String.valueOf(row.get("draft_kind")));
            row.put("is_counter_sale", counterSale);
            if (row.get("cash_amount") == null) {
                row.put("cash_amount", 0);
            }
            if (row.get("created_by") != null) {
                IdentityApi.UserView u = users.get(((Number) row.get("created_by")).longValue());
                if (u != null) {
                    row.put("created_by_name", u.fullName());
                }
            }
            if (row.get("processed_by") != null) {
                IdentityApi.UserView u = users.get(((Number) row.get("processed_by")).longValue());
                if (u != null) {
                    row.put("processed_by_name", u.fullName());
                }
            }
            attachDualDate(row, "transaction_date", "transaction_dual_date");
        }
        return drafts.stream().map(DraftLedgerResponse::fromMap).toList();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public DebtFinanceResponse debtAndFinance() {
        return new DebtFinanceResponse(
                (List) reportingApi.debtAging(),
                (List) reportingApi.farmProfit()
        );
    }

    private void attachDualDate(Map<String, Object> row, String sourceKey, String targetKey) {
        Object val = row.get(sourceKey);
        LocalDate solar = toLocalDate(val);
        if (solar != null) {
            DualDate dual = lunarCalendarService.toDualDate(solar);
            row.put(targetKey, dual);
        }
    }

    private static LocalDate toLocalDate(Object val) {
        if (val instanceof LocalDate ld) {
            return ld;
        }
        if (val instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (val instanceof java.sql.Timestamp ts) {
            return ts.toLocalDateTime().toLocalDate();
        }
        if (val instanceof java.time.LocalDateTime ldt) {
            return ldt.toLocalDate();
        }
        if (val instanceof String s && !s.isBlank()) {
            return LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s);
        }
        return null;
    }
}
