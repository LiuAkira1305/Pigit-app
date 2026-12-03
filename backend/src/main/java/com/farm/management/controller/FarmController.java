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
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/farm")
public class FarmController {

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public FarmController(JdbcTemplate jdbc, AuditService auditService) {
        this.jdbc = jdbc;
        this.auditService = auditService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','FARM_STAFF')")
    public Map<String, Object> overview(@AuthenticationPrincipal UserPrincipal principal) {
        boolean isFarmStaff = "FARM_STAFF".equals(principal.roleCode());

        List<Map<String, Object>> farms = isFarmStaff
                ? jdbc.queryForList("""
                    SELECT f.farm_id, f.farm_name, f.address
                    FROM farms f JOIN employee_farms ef ON ef.farm_id = f.farm_id
                    WHERE ef.user_id = ? AND f.is_active = TRUE
                    ORDER BY f.farm_id
                """, principal.userId())
                : jdbc.queryForList("SELECT farm_id, farm_name, address FROM farms WHERE is_active = TRUE ORDER BY farm_id");

        List<Map<String, Object>> pens = isFarmStaff
                ? jdbc.queryForList("""
                    SELECT p.pen_id, p.farm_id, p.pen_name, f.farm_name,
                           a.allocation_id, a.initial_qty, a.current_qty, a.allocated_date, a.status,
                           ib.batch_code, ib.source, ib.expected_export_date,
                           (SELECT COUNT(*) FROM pig_health_reports h WHERE h.allocation_id = a.allocation_id AND h.status = 'NEEDS_RESOLUTION') AS active_alerts
                    FROM pens p
                    JOIN farms f ON f.farm_id = p.farm_id
                    JOIN employee_farms ef ON ef.farm_id = f.farm_id AND ef.user_id = ?
                    LEFT JOIN pig_batch_allocations a ON a.pen_id = p.pen_id AND a.status = 'RAISING'
                    LEFT JOIN pig_import_batches ib ON ib.import_batch_id = a.import_batch_id
                    WHERE p.is_active = TRUE
                    ORDER BY p.pen_id
                """, principal.userId())
                : jdbc.queryForList("""
                    SELECT p.pen_id, p.farm_id, p.pen_name, f.farm_name,
                           a.allocation_id, a.initial_qty, a.current_qty, a.allocated_date, a.status,
                           ib.batch_code, ib.source, ib.expected_export_date,
                           (SELECT COUNT(*) FROM pig_health_reports h WHERE h.allocation_id = a.allocation_id AND h.status = 'NEEDS_RESOLUTION') AS active_alerts
                    FROM pens p
                    JOIN farms f ON f.farm_id = p.farm_id
                    LEFT JOIN pig_batch_allocations a ON a.pen_id = p.pen_id AND a.status = 'RAISING'
                    LEFT JOIN pig_import_batches ib ON ib.import_batch_id = a.import_batch_id
                    WHERE p.is_active = TRUE
                    ORDER BY p.pen_id
                """);

        List<Map<String, Object>> allocations = isFarmStaff
                ? jdbc.queryForList("""
                    SELECT a.allocation_id, a.import_batch_id, a.pen_id, a.allocated_date,
                           a.initial_qty, a.current_qty, a.status,
                           p.pen_name, f.farm_id, f.farm_name,
                           ib.batch_code, ib.import_date, ib.expected_export_date, ib.source,
                           DATEDIFF(CURDATE(), ib.import_date) AS days_raised,
                           st.dead_qty, st.sold_qty,
                           vc.revenue, vc.seed_cost, vc.feed_cost, vc.medicine_cost,
                           COALESCE((SELECT SUM(fu.quantity) FROM feed_usages fu WHERE fu.allocation_id = a.allocation_id), 0) AS total_feed_bags
                    FROM pig_batch_allocations a
                    JOIN pens p ON p.pen_id = a.pen_id
                    JOIN farms f ON f.farm_id = p.farm_id
                    JOIN employee_farms ef ON ef.farm_id = f.farm_id AND ef.user_id = ?
                    JOIN pig_import_batches ib ON ib.import_batch_id = a.import_batch_id
                    LEFT JOIN v_pig_allocation_stats st ON st.allocation_id = a.allocation_id
                    LEFT JOIN v_allocation_costs vc ON vc.allocation_id = a.allocation_id
                    ORDER BY a.allocation_id ASC
                """, principal.userId())
                : jdbc.queryForList("""
                    SELECT a.allocation_id, a.import_batch_id, a.pen_id, a.allocated_date,
                           a.initial_qty, a.current_qty, a.status,
                           p.pen_name, f.farm_id, f.farm_name,
                           ib.batch_code, ib.import_date, ib.expected_export_date, ib.source,
                           DATEDIFF(CURDATE(), ib.import_date) AS days_raised,
                           st.dead_qty, st.sold_qty,
                           vc.revenue, vc.seed_cost, vc.feed_cost, vc.medicine_cost,
                           COALESCE((SELECT SUM(fu.quantity) FROM feed_usages fu WHERE fu.allocation_id = a.allocation_id), 0) AS total_feed_bags
                    FROM pig_batch_allocations a
                    JOIN pens p ON p.pen_id = a.pen_id
                    JOIN farms f ON f.farm_id = p.farm_id
                    JOIN pig_import_batches ib ON ib.import_batch_id = a.import_batch_id
                    LEFT JOIN v_pig_allocation_stats st ON st.allocation_id = a.allocation_id
                    LEFT JOIN v_allocation_costs vc ON vc.allocation_id = a.allocation_id
                    ORDER BY a.allocation_id ASC
                """);

        List<Map<String, Object>> healthReports = isFarmStaff
                ? jdbc.queryForList("""
                    SELECT h.health_id, h.allocation_id, h.report_date, h.sick_qty, h.symptoms,
                           h.status, h.treatment_note, h.treatment_cost, h.resolved_at,
                           p.pen_name, f.farm_name,
                           u1.full_name AS reported_by_name, u2.full_name AS resolved_by_name
                    FROM pig_health_reports h
                    JOIN pig_batch_allocations a ON a.allocation_id = h.allocation_id
                    JOIN pens p ON p.pen_id = a.pen_id
                    JOIN farms f ON f.farm_id = p.farm_id
                    JOIN employee_farms ef ON ef.farm_id = f.farm_id AND ef.user_id = ?
                    JOIN users u1 ON u1.user_id = h.reported_by
                    LEFT JOIN users u2 ON u2.user_id = h.resolved_by
                    ORDER BY FIELD(h.status, 'NEEDS_RESOLUTION', 'RESOLVED'), h.health_id DESC
                """, principal.userId())
                : jdbc.queryForList("""
                    SELECT h.health_id, h.allocation_id, h.report_date, h.sick_qty, h.symptoms,
                           h.status, h.treatment_note, h.treatment_cost, h.resolved_at,
                           p.pen_name, f.farm_name,
                           u1.full_name AS reported_by_name, u2.full_name AS resolved_by_name
                    FROM pig_health_reports h
                    JOIN pig_batch_allocations a ON a.allocation_id = h.allocation_id
                    JOIN pens p ON p.pen_id = a.pen_id
                    JOIN farms f ON f.farm_id = p.farm_id
                    JOIN users u1 ON u1.user_id = h.reported_by
                    LEFT JOIN users u2 ON u2.user_id = h.resolved_by
                    ORDER BY FIELD(h.status, 'NEEDS_RESOLUTION', 'RESOLVED'), h.health_id DESC
                """);

        List<Map<String, Object>> feedLogs = jdbc.queryForList("""
            SELECT fu.usage_id, fu.usage_date, fu.quantity, fu.unit, fu.unit_cost,
                   p.pen_name, f.farm_name,
                   COALESCE(pr.product_name, fu.feed_name) AS feed_label,
                   u.full_name AS recorded_by_name
            FROM feed_usages fu
            JOIN farms f ON f.farm_id = fu.farm_id
            LEFT JOIN pens p ON p.pen_id = fu.pen_id
            LEFT JOIN products pr ON pr.product_id = fu.product_id
            JOIN users u ON u.user_id = fu.recorded_by
            ORDER BY fu.usage_id DESC
            LIMIT 15
        """);

        return Map.of(
                "farms", farms,
                "pens", pens,
                "allocations", allocations,
                "healthReports", healthReports,
                "feedLogs", feedLogs
        );
    }

    @PostMapping("/pens")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> createPen(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long farmId = ((Number) body.get("farmId")).longValue();
        String penName = String.valueOf(body.getOrDefault("penName", "")).trim();
        if (penName.isEmpty()) {
            throw new IllegalArgumentException("Tên ô chuồng không được để trống.");
        }
        jdbc.update("INSERT INTO pens (farm_id, pen_name) VALUES (?, ?)", farmId, penName);
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        auditService.log(admin.userId(), "CREATE_PEN", "pens", id, request.getRemoteAddr());
        return Map.of("penId", id, "message", "Đã thêm ô chuồng " + penName + " thành công.");
    }

    @PostMapping("/feed-logs")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    @Transactional
    public Map<String, Object> logFeed(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long allocationId = ((Number) body.get("allocationId")).longValue();
        Long productId = ((Number) body.get("productId")).longValue();
        int bags = ((Number) body.get("bags")).intValue();
        if (bags <= 0) {
            throw new IllegalArgumentException("Số bao cám phải lớn hơn 0.");
        }

        Map<String, Object> alloc = jdbc.queryForMap("""
            SELECT a.pen_id, p.farm_id
            FROM pig_batch_allocations a JOIN pens p ON p.pen_id = a.pen_id
            WHERE a.allocation_id = ?
        """, allocationId);
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        Long penId = ((Number) alloc.get("pen_id")).longValue();

        enforceFarmAccess(principal, farmId);

        Long unitCost = jdbc.queryForObject("SELECT import_price FROM products WHERE product_id = ?", Long.class, productId);

        jdbc.update("""
            INSERT INTO feed_usages (farm_id, pen_id, allocation_id, source, product_id, quantity, unit, unit_cost, usage_date, recorded_by)
            VALUES (?, ?, ?, 'WAREHOUSE', ?, ?, 'bao', ?, ?, ?)
        """, farmId, penId, allocationId, productId, bags, unitCost != null ? unitCost : 0L, LocalDate.now(), principal.userId());
        Long usageId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbc.update("""
            INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, feed_usage_id, note, created_by)
            VALUES (?, ?, ?, 'FEED_ISSUE', ?, 'Xuất cám cho heo ăn tại chuồng', ?)
        """, productId, farmId, -bags, usageId, principal.userId());

        int updated = jdbc.update(
                "UPDATE inventories SET quantity = quantity - ?, version = version + 1 WHERE product_id = ? AND location_key = ? AND quantity >= ?",
                bags, productId, farmId, bags
        );
        if (updated == 0) {
            // Fallback to home warehouse if farm warehouse doesn't have enough cache
            int homeUpdated = jdbc.update(
                    "UPDATE inventories SET quantity = quantity - ?, version = version + 1 WHERE product_id = ? AND location_key = 0 AND quantity >= ?",
                    bags, productId, bags
            );
            if (homeUpdated == 0) {
                throw new IllegalStateException("Tồn kho cám không đủ để xuất " + bags + " bao.");
            }
        }

        auditService.log(principal.userId(), "LOG_FEED", "feed_usages", usageId, request.getRemoteAddr());
        return Map.of("usageId", usageId, "message", "Đã ghi nhận cho ăn " + bags + " bao cám và trừ tồn kho!");
    }

    @PostMapping("/health-reports")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    @Transactional
    public Map<String, Object> reportHealth(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long allocationId = ((Number) body.get("allocationId")).longValue();
        int sickQty = body.get("sickQty") != null ? ((Number) body.get("sickQty")).intValue() : 0;
        int deadQty = body.get("deadQty") != null ? ((Number) body.get("deadQty")).intValue() : 0;
        String symptoms = String.valueOf(body.getOrDefault("symptoms", "")).trim();

        Map<String, Object> alloc = jdbc.queryForMap("""
            SELECT a.current_qty, p.farm_id, p.pen_name
            FROM pig_batch_allocations a JOIN pens p ON p.pen_id = a.pen_id
            WHERE a.allocation_id = ?
        """, allocationId);
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        String penName = (String) alloc.get("pen_name");

        enforceFarmAccess(principal, farmId);

        Long healthId = null;
        if (sickQty > 0) {
            jdbc.update("""
                INSERT INTO pig_health_reports (allocation_id, report_date, sick_qty, symptoms, status, reported_by)
                VALUES (?, ?, ?, ?, 'NEEDS_RESOLUTION', ?)
            """, allocationId, LocalDate.now(), sickQty, symptoms, principal.userId());
            healthId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            auditService.notifyAdmin("PIG_SICK", penName + " báo " + sickQty + " con heo cần kiểm tra thú y", "PIG_HEALTH", healthId);
        }

        if (deadQty > 0) {
            int currentQty = ((Number) alloc.get("current_qty")).intValue();
            if (deadQty > currentQty) {
                throw new IllegalArgumentException("Số con hao hụt vượt quá số lượng đang nuôi trong ô.");
            }
            jdbc.update("""
                INSERT INTO pig_deaths (allocation_id, dead_qty, reason, report_date, reported_by)
                VALUES (?, ?, ?, ?, ?)
            """, allocationId, deadQty, symptoms, LocalDate.now(), principal.userId());
            jdbc.update("UPDATE pig_batch_allocations SET current_qty = current_qty - ? WHERE allocation_id = ?",
                    deadQty, allocationId);
        }

        auditService.log(principal.userId(), "REPORT_PIG_HEALTH", "pig_health_reports", healthId, request.getRemoteAddr());
        return Map.of("healthId", healthId != null ? healthId : 0L, "message", "Đã gửi báo cáo sức khỏe đàn heo về chủ trại!");
    }

    @PostMapping("/health-reports/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> resolveHealth(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String note = String.valueOf(body.getOrDefault("treatmentNote", "")).trim();
        long cost = body.get("treatmentCost") != null ? ((Number) body.get("treatmentCost")).longValue() : 0L;

        jdbc.update("""
            UPDATE pig_health_reports
            SET status = 'RESOLVED', treatment_note = ?, treatment_cost = ?, resolved_by = ?, resolved_at = UTC_TIMESTAMP()
            WHERE health_id = ?
        """, note, cost, admin.userId(), id);

        auditService.log(admin.userId(), "RESOLVE_HEALTH", "pig_health_reports", id, request.getRemoteAddr());
        return Map.of("message", "Đã lưu phác đồ điều trị và cộng chi phí thuốc vào sổ trại!");
    }

    @PostMapping("/harvest")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> harvest(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long allocationId = ((Number) body.get("allocationId")).longValue();
        int soldQty = ((Number) body.get("soldQty")).intValue();
        double totalWeightKg = ((Number) body.get("totalWeightKg")).doubleValue();
        long pricePerKg = ((Number) body.get("pricePerKg")).longValue();
        String buyer = String.valueOf(body.getOrDefault("buyer", "Thương lái")).trim();

        Integer currentQty = jdbc.queryForObject("SELECT current_qty FROM pig_batch_allocations WHERE allocation_id = ?", Integer.class, allocationId);
        if (currentQty == null || soldQty <= 0 || soldQty > currentQty) {
            throw new IllegalArgumentException("Số con xuất bán không hợp lệ (hiện còn " + currentQty + " con).");
        }

        long revenue = Math.round(totalWeightKg * pricePerKg);
        jdbc.update("""
            INSERT INTO pig_sales (allocation_id, sale_date, qty, total_weight_kg, total_revenue, buyer, recorded_by)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """, allocationId, LocalDate.now(), soldQty, totalWeightKg, revenue, buyer, admin.userId());
        Long saleId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        int remaining = currentQty - soldQty;
        if (remaining == 0) {
            jdbc.update("UPDATE pig_batch_allocations SET current_qty = 0, status = 'CLOSED', actual_export_date = ? WHERE allocation_id = ?",
                    LocalDate.now(), allocationId);
        } else {
            jdbc.update("UPDATE pig_batch_allocations SET current_qty = ? WHERE allocation_id = ?", remaining, allocationId);
        }

        auditService.log(admin.userId(), "PIG_HARVEST", "pig_sales", saleId, request.getRemoteAddr());
        return Map.of("saleId", saleId, "revenue", revenue, "message", "Đã chốt xuất chuồng " + soldQty + " con heo thành công!");
    }

    private void enforceFarmAccess(UserPrincipal principal, Long farmId) {
        if ("FARM_STAFF".equals(principal.roleCode())) {
            Integer assigned = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM employee_farms WHERE user_id = ? AND farm_id = ?",
                    Integer.class, principal.userId(), farmId
            );
            if (assigned == null || assigned == 0) {
                throw new SecurityException("Bạn không được phân công thao tác tại trang trại này.");
            }
        }
    }
}
