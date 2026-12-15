package com.pigit.farm.infrastructure;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.time.BusinessClock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class FarmRepository {

    private final JdbcTemplate jdbc;
    private final BusinessClock clock;

    public FarmRepository(JdbcTemplate jdbc, BusinessClock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    // ---- Farms CRUD ----

    public List<Map<String, Object>> listFarmsForStaff(Long userId) {
        return jdbc.queryForList("""
                SELECT f.farm_id, f.farm_name, f.address, f.is_active
                FROM farms f JOIN employee_farms ef ON ef.farm_id = f.farm_id
                WHERE ef.user_id = ? AND f.is_active = TRUE
                ORDER BY f.farm_id
                """, userId);
    }

    public List<Map<String, Object>> listAllActiveFarms() {
        return jdbc.queryForList(
                "SELECT farm_id, farm_name, address, is_active FROM farms WHERE is_active = TRUE ORDER BY farm_id"
        );
    }

    public List<Map<String, Object>> listAllFarms() {
        return jdbc.queryForList(
                "SELECT farm_id, farm_name, address, is_active FROM farms ORDER BY farm_id"
        );
    }

    public Long insertFarm(String farmName, String address) {
        jdbc.update("INSERT INTO farms (farm_name, address) VALUES (?, ?)", farmName, address);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void updateFarm(Long farmId, String farmName, String address) {
        int updated = jdbc.update(
                "UPDATE farms SET farm_name = ?, address = ? WHERE farm_id = ? AND is_active = TRUE",
                farmName, address, farmId
        );
        if (updated == 0) {
            throw BusinessException.notFound("Không tìm thấy trang trại #" + farmId);
        }
    }

    public void softDeleteFarm(Long farmId) {
        int updated = jdbc.update(
                "UPDATE farms SET is_active = FALSE WHERE farm_id = ? AND is_active = TRUE",
                farmId
        );
        if (updated == 0) {
            throw BusinessException.notFound("Không tìm thấy trang trại #" + farmId);
        }
    }

    public boolean farmExists(Long farmId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM farms WHERE farm_id = ? AND is_active = TRUE",
                Integer.class, farmId
        );
        return count != null && count > 0;
    }

    // ---- Employee farms ----

    public List<Map<String, Object>> listEmployeesForFarm(Long farmId) {
        return jdbc.queryForList("""
                SELECT ef.user_id
                FROM employee_farms ef
                WHERE ef.farm_id = ?
                ORDER BY ef.user_id
                """, farmId);
    }

    public void assignEmployee(Long userId, Long farmId) {
        jdbc.update(
                "INSERT IGNORE INTO employee_farms (user_id, farm_id) VALUES (?, ?)",
                userId, farmId
        );
    }

    public void unassignEmployee(Long userId, Long farmId) {
        jdbc.update("DELETE FROM employee_farms WHERE user_id = ? AND farm_id = ?", userId, farmId);
    }

    public List<Long> listFarmIdsForUser(Long userId) {
        return jdbc.queryForList(
                "SELECT farm_id FROM employee_farms WHERE user_id = ? ORDER BY farm_id ASC",
                Long.class,
                userId
        );
    }

    public Map<Long, List<Long>> listAllUserFarmIds() {
        Map<Long, List<Long>> result = new java.util.HashMap<>();
        jdbc.query("SELECT user_id, farm_id FROM employee_farms ORDER BY user_id, farm_id", rs -> {
            long uid = rs.getLong("user_id");
            long fid = rs.getLong("farm_id");
            result.computeIfAbsent(uid, k -> new java.util.ArrayList<>()).add(fid);
        });
        return result;
    }

    public void clearFarmsForUser(Long userId) {
        jdbc.update("DELETE FROM employee_farms WHERE user_id = ?", userId);
    }

    // ---- Pens / overview ----

    public List<Map<String, Object>> listPensForStaff(Long userId) {
        return jdbc.queryForList("""
                SELECT p.pen_id, p.farm_id, p.pen_name, f.farm_name,
                       a.allocation_id, a.initial_qty, a.current_qty, a.allocated_date, a.status,
                       ib.batch_code, ib.expected_export_date,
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
        // Operational fields only — no supplier (source) or financial costs for FARM_STAFF.
        return jdbc.queryForList("""
                SELECT a.allocation_id, a.import_batch_id, a.pen_id, a.allocated_date,
                       a.initial_qty, a.current_qty, a.status,
                       p.pen_name, f.farm_id, f.farm_name,
                       ib.batch_code, ib.import_date, ib.expected_export_date,
                       DATEDIFF(CURDATE(), ib.import_date) AS days_raised,
                       st.dead_qty, st.sold_qty,
                       COALESCE((SELECT SUM(fu.quantity) FROM feed_usages fu WHERE fu.allocation_id = a.allocation_id), 0) AS total_feed_bags
                FROM pig_batch_allocations a
                JOIN pens p ON p.pen_id = a.pen_id
                JOIN farms f ON f.farm_id = p.farm_id
                JOIN employee_farms ef ON ef.farm_id = f.farm_id AND ef.user_id = ?
                JOIN pig_import_batches ib ON ib.import_batch_id = a.import_batch_id
                LEFT JOIN v_pig_allocation_stats st ON st.allocation_id = a.allocation_id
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
                       h.reported_by, h.resolved_by,
                       p.pen_name, f.farm_name
                FROM pig_health_reports h
                JOIN pig_batch_allocations a ON a.allocation_id = h.allocation_id
                JOIN pens p ON p.pen_id = a.pen_id
                JOIN farms f ON f.farm_id = p.farm_id
                JOIN employee_farms ef ON ef.farm_id = f.farm_id AND ef.user_id = ?
                ORDER BY FIELD(h.status, 'NEEDS_RESOLUTION', 'RESOLVED'), h.health_id DESC
                """, userId);
    }

    public List<Map<String, Object>> listAllHealthReports() {
        return jdbc.queryForList("""
                SELECT h.health_id, h.allocation_id, h.report_date, h.sick_qty, h.symptoms,
                       h.status, h.treatment_note, h.treatment_cost, h.resolved_at,
                       h.reported_by, h.resolved_by,
                       p.pen_name, f.farm_name
                FROM pig_health_reports h
                JOIN pig_batch_allocations a ON a.allocation_id = h.allocation_id
                JOIN pens p ON p.pen_id = a.pen_id
                JOIN farms f ON f.farm_id = p.farm_id
                ORDER BY FIELD(h.status, 'NEEDS_RESOLUTION', 'RESOLVED'), h.health_id DESC
                """);
    }

    public List<Map<String, Object>> recentFeedLogs() {
        return jdbc.queryForList("""
                SELECT fu.usage_id, fu.usage_date, fu.quantity, fu.unit, fu.unit_cost, fu.source,
                       fu.product_id, fu.feed_name, fu.recorded_by,
                       p.pen_name, f.farm_name, f.farm_id
                FROM feed_usages fu
                JOIN farms f ON f.farm_id = fu.farm_id
                LEFT JOIN pens p ON p.pen_id = fu.pen_id
                ORDER BY fu.usage_id DESC
                LIMIT 15
                """);
    }

    public List<Map<String, Object>> recentFeedLogsForStaff(Long userId) {
        return jdbc.queryForList("""
                SELECT fu.usage_id, fu.usage_date, fu.quantity, fu.unit, fu.unit_cost, fu.source,
                       fu.product_id, fu.feed_name, fu.recorded_by,
                       p.pen_name, f.farm_name, f.farm_id
                FROM feed_usages fu
                JOIN farms f ON f.farm_id = fu.farm_id
                JOIN employee_farms ef ON ef.farm_id = f.farm_id AND ef.user_id = ?
                LEFT JOIN pens p ON p.pen_id = fu.pen_id
                ORDER BY fu.usage_id DESC
                LIMIT 15
                """, userId);
    }

    public Long insertPen(Long farmId, String penName) {
        jdbc.update("INSERT INTO pens (farm_id, pen_name) VALUES (?, ?)", farmId, penName);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Map<String, Object> findPen(Long penId) {
        return jdbc.queryForMap(
                "SELECT pen_id, farm_id, pen_name, is_active FROM pens WHERE pen_id = ?",
                penId
        );
    }

    // ---- Pig import batches & allocations ----

    public List<Map<String, Object>> listPigImportBatches() {
        return jdbc.queryForList("""
                SELECT ib.*, COALESCE(SUM(a.initial_qty), 0) AS allocated_qty
                FROM pig_import_batches ib
                LEFT JOIN pig_batch_allocations a ON a.import_batch_id = ib.import_batch_id
                GROUP BY ib.import_batch_id
                ORDER BY ib.import_batch_id DESC
                """);
    }

    /**
     * Batches allocated to farms the staff is assigned to.
     * Omits supplier/financial fields (source, purchase_cost, note, total_qty, created_by).
     */
    public List<Map<String, Object>> listPigImportBatchesForStaff(Long userId) {
        return jdbc.queryForList("""
                SELECT ib.import_batch_id, ib.batch_code, ib.import_date, ib.pig_type,
                       ib.expected_export_date,
                       COALESCE(SUM(a.initial_qty), 0) AS allocated_qty
                FROM pig_import_batches ib
                JOIN pig_batch_allocations a ON a.import_batch_id = ib.import_batch_id
                JOIN pens p ON p.pen_id = a.pen_id
                JOIN employee_farms ef ON ef.farm_id = p.farm_id AND ef.user_id = ?
                GROUP BY ib.import_batch_id
                ORDER BY ib.import_batch_id DESC
                """, userId);
    }

    public Long insertPigImportBatch(
            String batchCode,
            LocalDate importDate,
            String source,
            String pigType,
            int totalQty,
            long purchaseCost,
            String note,
            Long createdBy
    ) {
        jdbc.update("""
                INSERT INTO pig_import_batches (batch_code, import_date, source, pig_type, total_qty, purchase_cost, note, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, batchCode, importDate, source, pigType, totalQty, purchaseCost, note, createdBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Map<String, Object> findPigImportBatchForUpdate(Long importBatchId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT import_batch_id, batch_code, total_qty, purchase_cost
                FROM pig_import_batches
                WHERE import_batch_id = ?
                FOR UPDATE
                """, importBatchId);
        if (rows.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy lô heo #" + importBatchId);
        }
        return rows.get(0);
    }

    public int sumAllocatedQty(Long importBatchId) {
        Integer sum = jdbc.queryForObject(
                "SELECT COALESCE(SUM(initial_qty), 0) FROM pig_batch_allocations WHERE import_batch_id = ?",
                Integer.class, importBatchId
        );
        return sum != null ? sum : 0;
    }

    public Long insertAllocation(Long importBatchId, Long penId, LocalDate allocatedDate, int initialQty) {
        jdbc.update("""
                INSERT INTO pig_batch_allocations (import_batch_id, pen_id, allocated_date, initial_qty, current_qty, status)
                VALUES (?, ?, ?, ?, ?, 'RAISING')
                """, importBatchId, penId, allocatedDate, initialQty, initialQty);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ---- Feed / health / harvest ----

    public Map<String, Object> findAllocationFarmPen(Long allocationId) {
        return jdbc.queryForMap("""
                SELECT a.pen_id, a.status, p.farm_id
                FROM pig_batch_allocations a JOIN pens p ON p.pen_id = a.pen_id
                WHERE a.allocation_id = ?
                """, allocationId);
    }

    public Long insertWarehouseFeedUsage(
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

    public Long insertManualFeedUsage(
            Long farmId,
            Long penId,
            Long allocationId,
            String feedName,
            int quantity,
            String unit,
            long unitCost,
            LocalDate usageDate,
            Long recordedBy
    ) {
        jdbc.update("""
                INSERT INTO feed_usages (farm_id, pen_id, allocation_id, source, feed_name, quantity, unit, unit_cost, usage_date, recorded_by)
                VALUES (?, ?, ?, 'MANUAL', ?, ?, ?, ?, ?, ?)
                """, farmId, penId, allocationId, feedName, quantity, unit, unitCost, usageDate, recordedBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public Map<String, Object> lockAllocationForUpdate(Long allocationId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT a.allocation_id, a.current_qty, a.initial_qty, a.status, p.farm_id, p.pen_name
                FROM pig_batch_allocations a
                JOIN pens p ON p.pen_id = a.pen_id
                WHERE a.allocation_id = ?
                FOR UPDATE
                """, allocationId);
        if (rows.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy phân bổ đàn #" + allocationId);
        }
        return rows.get(0);
    }

    public Long insertHealthReport(Long allocationId, int sickQty, String symptoms, Long reportedBy) {
        jdbc.update("""
                INSERT INTO pig_health_reports (allocation_id, report_date, sick_qty, symptoms, status, reported_by)
                VALUES (?, ?, ?, ?, 'NEEDS_RESOLUTION', ?)
                """, allocationId, clock.today(), sickQty, symptoms, reportedBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void insertPigDeath(Long allocationId, int deadQty, String reason, Long reportedBy) {
        jdbc.update("""
                INSERT INTO pig_deaths (allocation_id, dead_qty, reason, report_date, reported_by)
                VALUES (?, ?, ?, ?, ?)
                """, allocationId, deadQty, reason, clock.today(), reportedBy);
    }

    public void deductAllocationQtyAndMaybeClose(Long allocationId, int deductQty) {
        jdbc.update(
                "UPDATE pig_batch_allocations SET current_qty = current_qty - ? WHERE allocation_id = ?",
                deductQty, allocationId
        );
        Integer remaining = jdbc.queryForObject(
                "SELECT current_qty FROM pig_batch_allocations WHERE allocation_id = ?",
                Integer.class, allocationId
        );
        if (remaining != null && remaining == 0) {
            jdbc.update("""
                    UPDATE pig_batch_allocations
                    SET status = 'CLOSED', actual_export_date = ?
                    WHERE allocation_id = ?
                    """, clock.today(), allocationId);
        }
    }

    public void resolveHealthReport(Long healthId, String note, long cost, Long resolvedBy) {
        int updated = jdbc.update("""
                UPDATE pig_health_reports
                SET status = 'RESOLVED', treatment_note = ?, treatment_cost = ?, resolved_by = ?, resolved_at = UTC_TIMESTAMP()
                WHERE health_id = ? AND status = 'NEEDS_RESOLUTION'
                """, note, cost, resolvedBy, healthId);
        if (updated == 0) {
            throw BusinessException.conflict(
                    com.pigit.shared.exception.ErrorCode.CONFLICT,
                    "Báo cáo sức khỏe #" + healthId + " không tồn tại hoặc đã được xử lý."
            );
        }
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
                """, allocationId, clock.today(), soldQty, totalWeightKg, revenue, buyer, recordedBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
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
