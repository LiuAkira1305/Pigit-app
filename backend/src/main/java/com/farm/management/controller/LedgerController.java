package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class LedgerController {

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public LedgerController(JdbcTemplate jdbc, AuditService auditService) {
        this.jdbc = jdbc;
        this.auditService = auditService;
    }

    // ==================== MAIN LEDGERS ====================

    @GetMapping("/ledgers")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public Map<String, Object> listLedgers() {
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
        Long totalDebit = jdbc.queryForObject("SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'DEBT'", Long.class);
        Long totalPaid = jdbc.queryForObject("SELECT COALESCE(SUM(amount), 0) FROM main_ledgers WHERE transaction_type = 'PAYMENT' AND source_type <> 'ADMIN_ADJUSTMENT'", Long.class);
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

    @GetMapping("/ledgers/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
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

    @PostMapping("/ledgers/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> adjustLedger(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long targetLedgerId = ((Number) body.get("ledgerId")).longValue();
        long signedAmount = ((Number) body.get("amount")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "Điều chỉnh bút toán sổ chính")).trim();

        if (signedAmount == 0) {
            throw new IllegalArgumentException("Số tiền điều chỉnh phải khác 0.");
        }

        List<Map<String, Object>> orig = jdbc.queryForList(
                "SELECT customer_id, amount FROM main_ledgers WHERE ledger_id = ?", targetLedgerId
        );
        if (orig.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy bút toán gốc #" + targetLedgerId);
        }

        Long customerId = ((Number) orig.get(0).get("customer_id")).longValue();
        Long origAmount = ((Number) orig.get(0).get("amount")).longValue();
        String txType = signedAmount > 0 ? "DEBT" : "PAYMENT";
        long absAmount = Math.abs(signedAmount);

        jdbc.update("""
            INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, adjusts_ledger_id, note, created_by, transaction_date)
            VALUES (?, ?, ?, 'ADMIN_ADJUSTMENT', ?, ?, ?, ?)
        """, customerId, txType, absAmount, targetLedgerId, note, admin.userId(), LocalDate.now());

        Long newLedgerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("""
            INSERT INTO ledger_audit_logs (ledger_id, admin_id, action, old_amount, new_amount, note)
            VALUES (?, ?, 'LEDGER_ADJUSTMENT', ?, ?, ?)
        """, newLedgerId, admin.userId(), origAmount, absAmount, note);

        auditService.log(admin.userId(), "LEDGER_ADJUSTMENT", "main_ledgers", newLedgerId, request.getRemoteAddr());
        return Map.of("ledgerId", newLedgerId, "message", "Đã lập phiếu điều chỉnh thành công.");
    }

    // ==================== DRAFT LEDGERS (STAGING + SSoD) ====================

    @GetMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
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

    @PostMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Transactional
    public Map<String, Object> createDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        String txType = String.valueOf(body.getOrDefault("transactionType", "DEBT")).toUpperCase();
        long amount = ((Number) body.get("amount")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "")).trim();

        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền giao dịch phải lớn hơn 0.");
        }

        jdbc.update("""
            INSERT INTO draft_ledgers (created_by, customer_id, transaction_type, amount, note, transaction_date, status)
            VALUES (?, ?, ?, ?, ?, ?, 'PENDING')
        """, principal.userId(), customerId, txType, amount, note, LocalDate.now());

        Long draftId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        auditService.notifyAdmin("ORDER_AWAITING_CONFIRM", "Có phiếu nháp mới #DN-" + draftId + " chờ duyệt", "DRAFT", draftId);
        auditService.log(principal.userId(), "CREATE_DRAFT", "draft_ledgers", draftId, request.getRemoteAddr());
        return Map.of("draftId", draftId, "message", "Đã lưu phiếu nháp #DN-" + draftId + " chờ duyệt!");
    }

    @PostMapping("/drafts/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> confirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        Map<String, Object> draft = requirePendingDraft(id);
        Long customerId = ((Number) draft.get("customer_id")).longValue();
        String txType = (String) draft.get("transaction_type");
        Long amount = ((Number) draft.get("amount")).longValue();
        String note = (String) draft.get("note");

        jdbc.update("UPDATE draft_ledgers SET status = 'CONFIRMED', processed_by = ?, processed_at = UTC_TIMESTAMP() WHERE draft_id = ?",
                admin.userId(), id);

        jdbc.update("""
            INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, draft_id, note, created_by, transaction_date)
            VALUES (?, ?, ?, 'DRAFT_APPROVED', ?, ?, ?, ?)
        """, customerId, txType, amount, id, note, admin.userId(), LocalDate.now());

        Long ledgerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("""
            INSERT INTO ledger_audit_logs (draft_id, ledger_id, admin_id, action, old_amount, new_amount, note)
            VALUES (?, ?, ?, 'CONFIRM', ?, ?, 'Duyệt phiếu nháp vào Sổ chính')
        """, id, ledgerId, admin.userId(), amount, amount);

        auditService.log(admin.userId(), "CONFIRM_DRAFT", "draft_ledgers", id, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã duyệt phiếu #DN-" + id + " vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> adjustAndConfirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Map<String, Object> draft = requirePendingDraft(id);
        Long customerId = ((Number) draft.get("customer_id")).longValue();
        String txType = (String) draft.get("transaction_type");
        Long oldAmount = ((Number) draft.get("amount")).longValue();
        long newAmount = ((Number) body.get("newAmount")).longValue();
        String adjustNote = String.valueOf(body.getOrDefault("note", "Điều chỉnh số tiền trước khi chốt sổ")).trim();

        if (newAmount <= 0) {
            throw new IllegalArgumentException("Số tiền chốt sổ phải lớn hơn 0.");
        }

        jdbc.update("UPDATE draft_ledgers SET status = 'ADJUSTED', processed_by = ?, processed_at = UTC_TIMESTAMP() WHERE draft_id = ?",
                admin.userId(), id);

        String combinedNote = (draft.get("note") != null ? draft.get("note") + " · " : "") + "Chỉnh lại: " + adjustNote;
        jdbc.update("""
            INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, draft_id, note, created_by, transaction_date)
            VALUES (?, ?, ?, 'DRAFT_APPROVED', ?, ?, ?, ?)
        """, customerId, txType, newAmount, id, combinedNote, admin.userId(), LocalDate.now());

        Long ledgerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("""
            INSERT INTO ledger_audit_logs (draft_id, ledger_id, admin_id, action, old_amount, new_amount, note)
            VALUES (?, ?, ?, 'ADJUST', ?, ?, ?)
        """, id, ledgerId, admin.userId(), oldAmount, newAmount, adjustNote);

        auditService.log(admin.userId(), "ADJUST_DRAFT", "draft_ledgers", id, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã chỉnh tiền và chốt vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> cancelDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        Map<String, Object> draft = requirePendingDraft(id);
        Long oldAmount = ((Number) draft.get("amount")).longValue();
        String reason = body != null ? String.valueOf(body.getOrDefault("reason", "Hủy phiếu nháp")) : "Hủy phiếu nháp";

        jdbc.update("UPDATE draft_ledgers SET status = 'CANCELLED', cancel_reason = ?, processed_by = ?, processed_at = UTC_TIMESTAMP() WHERE draft_id = ?",
                reason, admin.userId(), id);

        jdbc.update("""
            INSERT INTO ledger_audit_logs (draft_id, admin_id, action, old_amount, new_amount, note)
            VALUES (?, ?, 'CANCEL', ?, 0, ?)
        """, id, admin.userId(), oldAmount, reason);

        auditService.log(admin.userId(), "CANCEL_DRAFT", "draft_ledgers", id, request.getRemoteAddr());
        return Map.of("message", "Đã hủy phiếu nháp #DN-" + id + ".");
    }

    // ==================== DEBT & FINANCE ====================

    @GetMapping("/debt/summary")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> debtAndFinance() {
        List<Map<String, Object>> agingRows = jdbc.queryForList("""
            SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.note,
                   COALESCE(vb.current_debt, 0) AS total_debt,
                   COALESCE(vb.total_paid, 0) AS total_paid,
                   COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) <= 30 THEN l.amount ELSE 0 END), 0) AS bucket_0_30,
                   COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) BETWEEN 31 AND 60 THEN l.amount ELSE 0 END), 0) AS bucket_31_60,
                   COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) BETWEEN 61 AND 90 THEN l.amount ELSE 0 END), 0) AS bucket_61_90,
                   COALESCE(SUM(CASE WHEN l.transaction_type = 'DEBT' AND DATEDIFF(CURDATE(), l.transaction_date) > 90 THEN l.amount ELSE 0 END), 0) AS bucket_over_90
            FROM customers c
            LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
            LEFT JOIN main_ledgers l ON l.customer_id = c.customer_id
            WHERE c.is_active = TRUE
            GROUP BY c.customer_id, c.full_name, c.phone, c.address_text, c.credit_limit, c.note, vb.current_debt, vb.total_paid
            ORDER BY total_debt DESC
        """);

        List<Map<String, Object>> farmProfit = jdbc.queryForList("""
            SELECT vc.allocation_id, p.pen_name, f.farm_name, ib.batch_code, a.initial_qty, a.current_qty, a.status,
                   vc.revenue, vc.seed_cost, vc.feed_cost, vc.medicine_cost,
                   COALESCE((SELECT SUM(flc.labor_cost) FROM v_farm_labor_cost flc WHERE flc.farm_id = f.farm_id), 0) AS labor_cost
            FROM v_allocation_costs vc
            JOIN pig_batch_allocations a ON a.allocation_id = vc.allocation_id
            JOIN pens p ON p.pen_id = vc.pen_id
            JOIN farms f ON f.farm_id = p.farm_id
            JOIN pig_import_batches ib ON ib.import_batch_id = vc.import_batch_id
            ORDER BY vc.allocation_id ASC
        """);

        return Map.of("agingDebts", agingRows, "farmProfit", farmProfit);
    }

    @PostMapping("/debt/settle")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> recordPayment(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        long amount = ((Number) body.get("amount")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "Khách trả nợ tại cửa hàng")).trim();

        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền thanh toán phải lớn hơn 0.");
        }

        jdbc.update("""
            INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, note, created_by, transaction_date)
            VALUES (?, 'PAYMENT', ?, 'ADMIN_DIRECT', ?, ?, ?)
        """, customerId, amount, note, admin.userId(), LocalDate.now());

        Long ledgerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("""
            INSERT INTO ledger_audit_logs (ledger_id, admin_id, action, new_amount, note)
            VALUES (?, ?, 'DIRECT_ENTRY', ?, ?)
        """, ledgerId, admin.userId(), amount, note);

        auditService.log(admin.userId(), "RECORD_PAYMENT", "main_ledgers", ledgerId, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã ghi nhận thu nợ thành công (#SC-" + ledgerId + ").");
    }

    private Map<String, Object> requirePendingDraft(Long draftId) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM draft_ledgers WHERE draft_id = ?", draftId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy phiếu nháp #" + draftId);
        }
        Map<String, Object> draft = rows.get(0);
        if (!"PENDING".equals(draft.get("status"))) {
            throw new IllegalStateException("Phiếu nháp này đã được xử lý và khóa.");
        }
        return draft;
    }
}
