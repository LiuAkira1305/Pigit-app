package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public CustomerController(JdbcTemplate jdbc, AuditService auditService) {
        this.jdbc = jdbc;
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<Map<String, Object>> listCustomers() {
        List<Map<String, Object>> customers = jdbc.queryForList("""
            SELECT c.customer_id, c.full_name, c.phone, c.address_text, c.user_id,
                   c.credit_limit, c.tier, c.is_active, c.note,
                   COALESCE(vb.current_debt, 0) AS current_debt,
                   COALESCE(vb.total_paid, 0) AS total_paid
            FROM customers c
            LEFT JOIN v_customer_balances vb ON vb.customer_id = c.customer_id
            WHERE c.is_active = TRUE
            ORDER BY c.customer_id ASC
        """);

        for (Map<String, Object> c : customers) {
            Long cid = ((Number) c.get("customer_id")).longValue();
            c.put("recentLedgers", jdbc.queryForList("""
                SELECT ledger_id, transaction_type, amount, source_type, note, transaction_date
                FROM main_ledgers
                WHERE customer_id = ?
                ORDER BY ledger_id DESC
                LIMIT 5
            """, cid));
            c.put("purchases", jdbc.queryForList("""
                SELECT p.product_code, p.product_name, vp.total_qty, vp.total_weight_kg
                FROM v_customer_purchases vp
                JOIN products p ON p.product_id = vp.product_id
                WHERE vp.customer_id = ?
            """, cid));
        }
        return customers;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> createCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        String phone = String.valueOf(body.getOrDefault("phone", "")).trim();
        String address = String.valueOf(body.getOrDefault("address", "")).trim();
        String tier = String.valueOf(body.getOrDefault("tier", "Hộ chăn nuôi lẻ")).trim();
        long creditLimit = body.get("creditLimit") != null ? ((Number) body.get("creditLimit")).longValue() : 50000000L;
        String note = String.valueOf(body.getOrDefault("note", "")).trim();

        if (name.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            throw new IllegalArgumentException("Tên, số điện thoại và địa chỉ khách hàng là bắt buộc.");
        }

        jdbc.update("""
            INSERT INTO customers (full_name, phone, address_text, credit_limit, tier, note)
            VALUES (?, ?, ?, ?, ?, ?)
        """, name, phone, address, creditLimit, tier, note);

        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        auditService.log(principal.userId(), "CREATE_CUSTOMER", "customers", id, request.getRemoteAddr());
        return Map.of("customerId", id, "message", "Đã thêm khách hàng " + name + " thành công.");
    }

    @PatchMapping("/{id}/credit-limit")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateCreditLimit(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        long limit = ((Number) body.get("creditLimit")).longValue();
        if (limit < 0) {
            throw new IllegalArgumentException("Hạn mức không được âm.");
        }
        jdbc.update("UPDATE customers SET credit_limit = ? WHERE customer_id = ?", limit, id);
        auditService.log(admin.userId(), "UPDATE_CREDIT_LIMIT", "customers", id, request.getRemoteAddr());
        return Map.of("customerId", id, "creditLimit", limit, "message", "Đã cập nhật hạn mức nợ thành công.");
    }
}
