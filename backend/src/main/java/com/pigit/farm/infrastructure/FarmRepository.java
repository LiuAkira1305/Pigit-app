package com.pigit.farm.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class FarmRepository {

    private final JdbcTemplate jdbc;

    public FarmRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> listFarmsForStaff(Long userId) {
        return jdbc.queryForList("""
                SELECT f.farm_id, f.farm_name, f.address
                FROM farms f JOIN employee_farms ef ON ef.farm_id = f.farm_id
                WHERE ef.user_id = ? AND f.is_active = TRUE
                ORDER BY f.farm_id
                """, userId);
    }

    public List<Map<String, Object>> listAllActiveFarms() {
        return jdbc.queryForList("SELECT farm_id, farm_name, address FROM farms WHERE is_active = TRUE ORDER BY farm_id");
    }

    public List<Map<String, Object>> listPensForStaff(Long userId) {
        return jdbc.queryForList("""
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
                """, userId);
    }

    public List<Map<String, Object>> listAllPens() {
        return jdbc.queryForList("""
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
    }

    public List<Map<String, Object>> listAllocationsForStaff(Long userId) {
        return jdbc.queryForList("""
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
                """, userId);
    }

    public List<Map<String, Object>> listAllAllocations() {
        return jdbc.queryForList("""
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
    }

    public List<Map<String, Object>> listHealthReportsForStaff(Long userId) {
        return jdbc.queryForList("""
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
                """, userId);
    }

    public List<Map<String, Object>> listAllHealthReports() {
        return jdbc.queryForList("""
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
    }

    public List<Map<String, Object>> recentFeedLogs() {
        return jdbc.queryForList("""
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
    }

    public Long insertPen(Long farmId, String penName) {
        jdbc.update("INSERT INTO pens (farm_id, pen_name) VALUES (?, ?)", farmId, penName);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Map<String, Object> findAllocationFarmPen(Long allocationId) {
        return jdbc.queryForMap("""
                SELECT a.pen_id, p.farm_id
                FROM pig_batch_allocations a JOIN pens p ON p.pen_id = a.pen_id
                WHERE a.allocation_id = ?
                """, allocationId);
    }

    public Long findProductImportPrice(Long productId) {
        return jdbc.queryForObject("SELECT import_price FROM products WHERE product_id = ?", Long.class, productId);
    }

    public Long insertFeedUsage(
            Long farmId,
            Long penId,
            Long allocationId,
            Long productId,
            int bags,
            long unitCost,
            LocalDate usageDate,
            Long recordedBy
    ) {
        jdbc.update("""
                INSERT INTO feed_usages (farm_id, pen_id, allocation_id, source, product_id, quantity, unit, unit_cost, usage_date, recorded_by)
                VALUES (?, ?, ?, 'WAREHOUSE', ?, ?, 'bao', ?, ?, ?)
                """, farmId, penId, allocationId, productId, bags, unitCost, usageDate, recordedBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Map<String, Object> findAllocationHealthContext(Long allocationId) {
        return jdbc.queryForMap("""
                SELECT a.current_qty, p.farm_id, p.pen_name
                FROM pig_batch_allocations a JOIN pens p ON p.pen_id = a.pen_id
                WHERE a.allocation_id = ?
                """, allocationId);
    }

    public Long insertHealthReport(Long allocationId, int sickQty, String symptoms, Long reportedBy) {
        jdbc.update("""
                INSERT INTO pig_health_reports (allocation_id, report_date, sick_qty, symptoms, status, reported_by)
                VALUES (?, ?, ?, ?, 'NEEDS_RESOLUTION', ?)
                """, allocationId, LocalDate.now(), sickQty, symptoms, reportedBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void insertPigDeath(Long allocationId, int deadQty, String reason, Long reportedBy) {
        jdbc.update("""
                INSERT INTO pig_deaths (allocation_id, dead_qty, reason, report_date, reported_by)
                VALUES (?, ?, ?, ?, ?)
                """, allocationId, deadQty, reason, LocalDate.now(), reportedBy);
        jdbc.update(
                "UPDATE pig_batch_allocations SET current_qty = current_qty - ? WHERE allocation_id = ?",
                deadQty, allocationId
        );
    }

    public void resolveHealthReport(Long healthId, String note, long cost, Long resolvedBy) {
        jdbc.update("""
                UPDATE pig_health_reports
                SET status = 'RESOLVED', treatment_note = ?, treatment_cost = ?, resolved_by = ?, resolved_at = UTC_TIMESTAMP()
                WHERE health_id = ?
                """, note, cost, resolvedBy, healthId);
    }

    public Integer findAllocationCurrentQty(Long allocationId) {
        return jdbc.queryForObject(
                "SELECT current_qty FROM pig_batch_allocations WHERE allocation_id = ?",
                Integer.class,
                allocationId
        );
    }

    public Long insertPigSale(
            Long allocationId,
            int soldQty,
            double totalWeightKg,
            long revenue,
            String buyer,
            Long recordedBy
    ) {
        jdbc.update("""
                INSERT INTO pig_sales (allocation_id, sale_date, qty, total_weight_kg, total_revenue, buyer, recorded_by)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, allocationId, LocalDate.now(), soldQty, totalWeightKg, revenue, buyer, recordedBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void updateAllocationAfterSale(Long allocationId, int remaining) {
        if (remaining == 0) {
            jdbc.update("""
                    UPDATE pig_batch_allocations SET current_qty = 0, status = 'CLOSED', actual_export_date = ?
                    WHERE allocation_id = ?
                    """, LocalDate.now(), allocationId);
        } else {
            jdbc.update("UPDATE pig_batch_allocations SET current_qty = ? WHERE allocation_id = ?", remaining, allocationId);
        }
    }

    public boolean isStaffAssignedToFarm(Long userId, Long farmId) {
        Integer assigned = jdbc.queryForObject(
                "SELECT COUNT(*) FROM employee_farms WHERE user_id = ? AND farm_id = ?",
                Integer.class,
                userId,
                farmId
        );
        return assigned != null && assigned > 0;
    }
}