package com.pigit.farm.infrastructure;

import com.pigit.farm.web.dto.response.FarmAllocationResponse;
import com.pigit.farm.web.dto.response.FarmFeedLogResponse;
import com.pigit.farm.web.dto.response.FarmHealthReportResponse;
import com.pigit.farm.web.dto.response.FarmItemResponse;
import com.pigit.farm.web.dto.response.FarmPenResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FarmRepository {

    private final JdbcTemplate jdbc;

    public FarmRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<FarmItemResponse> listFarmsForStaff(Long userId) {
        return jdbc.query("""
                SELECT f.farm_id, f.farm_name, f.address
                FROM farms f JOIN employee_farms ef ON ef.farm_id = f.farm_id
                WHERE ef.user_id = ? AND f.is_active = TRUE
                ORDER BY f.farm_id
                """, (rs, rowNum) -> mapFarmItem(rs), userId);
    }

    public List<FarmItemResponse> listAllActiveFarms() {
        return jdbc.query(
                "SELECT farm_id, farm_name, address FROM farms WHERE is_active = TRUE ORDER BY farm_id",
                (rs, rowNum) -> mapFarmItem(rs)
        );
    }

    public List<FarmPenResponse> listPensForStaff(Long userId) {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapPen(rs), userId);
    }

    public List<FarmPenResponse> listAllPens() {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapPen(rs));
    }

    public List<FarmAllocationResponse> listAllocationsForStaff(Long userId) {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapAllocation(rs), userId);
    }

    public List<FarmAllocationResponse> listAllAllocations() {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapAllocation(rs));
    }

    public List<FarmHealthReportResponse> listHealthReportsForStaff(Long userId) {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapHealthReport(rs), userId);
    }

    public List<FarmHealthReportResponse> listAllHealthReports() {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapHealthReport(rs));
    }

    public List<FarmFeedLogResponse> recentFeedLogs() {
        return jdbc.query("""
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
                """, (rs, rowNum) -> mapFeedLog(rs));
    }

    public Optional<AllocationContext> findAllocationContext(Long allocationId) {
        List<AllocationContext> rows = jdbc.query("""
                SELECT a.pen_id, a.current_qty, p.farm_id, p.pen_name
                FROM pig_batch_allocations a
                JOIN pens p ON p.pen_id = a.pen_id
                WHERE a.allocation_id = ?
                """, (rs, rowNum) -> new AllocationContext(
                rs.getLong("farm_id"),
                rs.getLong("pen_id"),
                rs.getString("pen_name"),
                rs.getInt("current_qty")
        ), allocationId);
        return rows.stream().findFirst();
    }

    public Long findProductImportPrice(Long productId) {
        return jdbc.queryForObject("SELECT import_price FROM products WHERE product_id = ?", Long.class, productId);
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

    private FarmItemResponse mapFarmItem(ResultSet rs) throws SQLException {
        return new FarmItemResponse(
                rs.getLong("farm_id"),
                rs.getString("farm_name"),
                rs.getString("address")
        );
    }

    private FarmPenResponse mapPen(ResultSet rs) throws SQLException {
        return new FarmPenResponse(
                rs.getLong("pen_id"),
                rs.getLong("farm_id"),
                rs.getString("pen_name"),
                rs.getString("farm_name"),
                getNullableLong(rs, "allocation_id"),
                getNullableInt(rs, "initial_qty"),
                getNullableInt(rs, "current_qty"),
                getLocalDate(rs, "allocated_date"),
                rs.getString("status"),
                rs.getString("batch_code"),
                rs.getString("source"),
                getLocalDate(rs, "expected_export_date"),
                rs.getLong("active_alerts")
        );
    }

    private FarmAllocationResponse mapAllocation(ResultSet rs) throws SQLException {
        return new FarmAllocationResponse(
                rs.getLong("allocation_id"),
                rs.getLong("import_batch_id"),
                rs.getLong("pen_id"),
                getLocalDate(rs, "allocated_date"),
                rs.getInt("initial_qty"),
                rs.getInt("current_qty"),
                rs.getString("status"),
                rs.getString("pen_name"),
                rs.getLong("farm_id"),
                rs.getString("farm_name"),
                rs.getString("batch_code"),
                getLocalDate(rs, "import_date"),
                getLocalDate(rs, "expected_export_date"),
                rs.getString("source"),
                getNullableInt(rs, "days_raised"),
                getNullableInt(rs, "dead_qty"),
                getNullableInt(rs, "sold_qty"),
                rs.getBigDecimal("revenue"),
                rs.getBigDecimal("seed_cost"),
                rs.getBigDecimal("feed_cost"),
                rs.getBigDecimal("medicine_cost"),
                rs.getBigDecimal("total_feed_bags")
        );
    }

    private FarmHealthReportResponse mapHealthReport(ResultSet rs) throws SQLException {
        return new FarmHealthReportResponse(
                rs.getLong("health_id"),
                rs.getLong("allocation_id"),
                getLocalDate(rs, "report_date"),
                rs.getInt("sick_qty"),
                rs.getString("symptoms"),
                rs.getString("status"),
                rs.getString("treatment_note"),
                rs.getLong("treatment_cost"),
                getLocalDateTime(rs, "resolved_at"),
                rs.getString("pen_name"),
                rs.getString("farm_name"),
                rs.getString("reported_by_name"),
                rs.getString("resolved_by_name")
        );
    }

    private FarmFeedLogResponse mapFeedLog(ResultSet rs) throws SQLException {
        return new FarmFeedLogResponse(
                rs.getLong("usage_id"),
                getLocalDate(rs, "usage_date"),
                rs.getInt("quantity"),
                rs.getString("unit"),
                rs.getLong("unit_cost"),
                rs.getString("pen_name"),
                rs.getString("farm_name"),
                rs.getString("feed_label"),
                rs.getString("recorded_by_name")
        );
    }

    private Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long val = rs.getLong(column);
        return rs.wasNull() ? null : val;
    }

    private Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int val = rs.getInt(column);
        return rs.wasNull() ? null : val;
    }

    private LocalDate getLocalDate(ResultSet rs, String column) throws SQLException {
        Date date = rs.getDate(column);
        return date != null ? date.toLocalDate() : null;
    }

    private LocalDateTime getLocalDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    public record AllocationContext(Long farmId, Long penId, String penName, int currentQty) {
    }
}
