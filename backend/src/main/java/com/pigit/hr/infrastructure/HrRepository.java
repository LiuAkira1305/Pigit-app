package com.pigit.hr.infrastructure;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class HrRepository {

    private final JdbcTemplate jdbc;
    private final BusinessClock clock;

    public HrRepository(JdbcTemplate jdbc, BusinessClock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public List<Map<String, Object>> listAllPayrolls() {
        return jdbc.queryForList("""
                SELECT p.payroll_id, p.user_id, p.pay_year, p.pay_month,
                       p.total_work_days, p.total_hours, p.total_overtime_hours,
                       p.calculated_amount, p.adjustment_amount, p.adjustment_note, p.final_amount, p.status,
                       sc.salary_type, sc.base_rate, sc.effective_from
                FROM payrolls p
                JOIN salary_configs sc ON sc.config_id = p.salary_config_id
                ORDER BY p.payroll_id ASC
                """);
    }

    public List<Map<String, Object>> listPayrollsForUser(Long userId) {
        return jdbc.queryForList("""
                SELECT p.payroll_id, p.user_id, p.pay_year, p.pay_month,
                       p.total_work_days, p.total_hours, p.total_overtime_hours,
                       p.calculated_amount, p.adjustment_amount, p.adjustment_note, p.final_amount, p.status,
                       sc.salary_type, sc.base_rate, sc.effective_from
                FROM payrolls p
                JOIN salary_configs sc ON sc.config_id = p.salary_config_id
                WHERE p.user_id = ?
                ORDER BY p.payroll_id ASC
                """, userId);
    }

    public List<Map<String, Object>> listRecentTimesheets() {
        return jdbc.queryForList("""
                SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                       ts.hours_worked, ts.overtime_hours, ts.note, ts.farm_id
                FROM timesheets ts
                ORDER BY ts.work_date DESC, ts.timesheet_id DESC
                LIMIT 30
                """);
    }

    public List<Map<String, Object>> listRecentTimesheetsForUser(Long userId) {
        return jdbc.queryForList("""
                SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                       ts.hours_worked, ts.overtime_hours, ts.note, ts.farm_id
                FROM timesheets ts
                WHERE ts.user_id = ?
                ORDER BY ts.work_date DESC, ts.timesheet_id DESC
                LIMIT 30
                """, userId);
    }

    // ---- Salary configs ----

    public List<Map<String, Object>> listSalaryConfigsBasic() {
        return jdbc.queryForList("""
                SELECT sc.config_id, sc.user_id, sc.salary_type, sc.base_rate,
                       sc.overtime_multiplier, sc.standard_hours_per_day,
                       sc.effective_from, sc.effective_to, sc.created_by
                FROM salary_configs sc
                ORDER BY sc.user_id ASC, sc.effective_from DESC
                """);
    }

    public List<Map<String, Object>> listSalaryConfigsBasicForUser(Long userId) {
        return jdbc.queryForList("""
                SELECT sc.config_id, sc.user_id, sc.salary_type, sc.base_rate,
                       sc.overtime_multiplier, sc.standard_hours_per_day,
                       sc.effective_from, sc.effective_to, sc.created_by
                FROM salary_configs sc
                WHERE sc.user_id = ?
                ORDER BY sc.effective_from DESC
                """, userId);
    }

    public Optional<Map<String, Object>> findOpenConfigForUpdate(Long userId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT config_id, user_id, salary_type, base_rate, overtime_multiplier,
                       standard_hours_per_day, effective_from, effective_to
                FROM salary_configs
                WHERE user_id = ? AND effective_to IS NULL
                FOR UPDATE
                """, userId);
        return rows.stream().findFirst();
    }

    public Optional<Map<String, Object>> findConfigEffectiveOn(Long userId, LocalDate onDate) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT config_id, user_id, salary_type, base_rate, overtime_multiplier,
                       standard_hours_per_day, effective_from, effective_to
                FROM salary_configs
                WHERE user_id = ?
                  AND effective_from <= ?
                  AND (effective_to IS NULL OR effective_to >= ?)
                ORDER BY effective_from DESC
                LIMIT 1
                """, userId, onDate, onDate);
        return rows.stream().findFirst();
    }

    public void closeConfig(Long configId, LocalDate effectiveTo) {
        jdbc.update("UPDATE salary_configs SET effective_to = ? WHERE config_id = ?", effectiveTo, configId);
    }

    public Long insertSalaryConfig(
            Long userId,
            String salaryType,
            long baseRate,
            double overtimeMultiplier,
            double standardHoursPerDay,
            LocalDate effectiveFrom,
            Long createdBy
    ) {
        jdbc.update("""
                INSERT INTO salary_configs
                  (user_id, salary_type, base_rate, overtime_multiplier, standard_hours_per_day, effective_from, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, userId, salaryType, baseRate, overtimeMultiplier, standardHoursPerDay, effectiveFrom, createdBy);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void deleteDraftSalaryConfig(Long configId) {
        Integer used = jdbc.queryForObject(
                "SELECT COUNT(*) FROM payrolls WHERE salary_config_id = ?",
                Integer.class, configId
        );
        if (used != null && used > 0) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Không thể xóa cấu hình lương đã được dùng trong bảng lương.");
        }
        jdbc.update("DELETE FROM salary_configs WHERE config_id = ?", configId);
    }

    public Optional<Map<String, Object>> findSalaryConfig(Long configId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM salary_configs WHERE config_id = ?", configId
        );
        return rows.stream().findFirst();
    }

    // ---- Timesheets ----

    public void upsertTimesheet(
            Long targetUserId,
            LocalDate workDate,
            boolean morning,
            boolean afternoon,
            Double hoursWorked,
            double otHours,
            Long farmId,
            String note,
            Long recordedBy
    ) {
        jdbc.update("""
                INSERT INTO timesheets (user_id, work_date, morning_worked, afternoon_worked, hours_worked, overtime_hours, farm_id, note, recorded_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                  morning_worked = VALUES(morning_worked),
                  afternoon_worked = VALUES(afternoon_worked),
                  hours_worked = VALUES(hours_worked),
                  overtime_hours = VALUES(overtime_hours),
                  farm_id = VALUES(farm_id),
                  note = VALUES(note),
                  recorded_by = VALUES(recorded_by)
                """, targetUserId, workDate, morning, afternoon, hoursWorked, otHours, farmId, note, recordedBy);
    }

    public Map<String, Object> aggregateTimesheetForMonth(Long userId, int year, int month) {
        return jdbc.queryForMap("""
                SELECT
                  COALESCE(SUM(
                    CASE
                      WHEN morning_worked AND afternoon_worked THEN 1.0
                      WHEN morning_worked OR afternoon_worked THEN 0.5
                      WHEN hours_worked IS NOT NULL AND hours_worked > 0 THEN 1.0
                      ELSE 0
                    END
                  ), 0) AS total_work_days,
                  COALESCE(SUM(COALESCE(hours_worked, 0)), 0) AS total_hours,
                  COALESCE(SUM(overtime_hours), 0) AS total_overtime_hours
                FROM timesheets
                WHERE user_id = ?
                  AND YEAR(work_date) = ?
                  AND MONTH(work_date) = ?
                """, userId, year, month);
    }

    // ---- Payrolls ----

    public List<Long> listEligiblePayrollUserIds() {
        return jdbc.queryForList("""
                SELECT DISTINCT sc.user_id
                FROM salary_configs sc
                JOIN users u ON u.user_id = sc.user_id
                JOIN roles r ON r.role_id = u.role_id
                WHERE u.is_active = TRUE
                  AND r.role_code IN ('SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')
                """, Long.class);
    }

    public Optional<Map<String, Object>> findPayroll(Long payrollId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM payrolls WHERE payroll_id = ?", payrollId
        );
        return rows.stream().findFirst();
    }

    public Optional<Map<String, Object>> findPayrollForUpdate(Long payrollId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM payrolls WHERE payroll_id = ? FOR UPDATE", payrollId
        );
        return rows.stream().findFirst();
    }

    public Optional<Long> findPayrollId(Long userId, int year, int month) {
        List<Long> ids = jdbc.query(
                "SELECT payroll_id FROM payrolls WHERE user_id = ? AND pay_year = ? AND pay_month = ?",
                (rs, rowNum) -> rs.getLong("payroll_id"),
                userId, year, month
        );
        return ids.stream().findFirst();
    }

    public Long insertPayroll(
            Long userId,
            int year,
            int month,
            Long salaryConfigId,
            double totalWorkDays,
            double totalHours,
            double totalOvertimeHours,
            long calculatedAmount
    ) {
        jdbc.update("""
                INSERT INTO payrolls
                  (user_id, pay_year, pay_month, salary_config_id,
                   total_work_days, total_hours, total_overtime_hours,
                   calculated_amount, adjustment_amount, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 'DRAFT')
                """, userId, year, month, salaryConfigId,
                totalWorkDays, totalHours, totalOvertimeHours, calculatedAmount);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    public void recalculatePayroll(
            Long payrollId,
            Long salaryConfigId,
            double totalWorkDays,
            double totalHours,
            double totalOvertimeHours,
            long calculatedAmount
    ) {
        jdbc.update("""
                UPDATE payrolls
                SET salary_config_id = ?,
                    total_work_days = ?,
                    total_hours = ?,
                    total_overtime_hours = ?,
                    calculated_amount = ?
                WHERE payroll_id = ? AND status = 'DRAFT'
                """, salaryConfigId, totalWorkDays, totalHours, totalOvertimeHours, calculatedAmount, payrollId);
    }

    public void adjustPayroll(Long payrollId, long adjustmentAmount, String adjustmentNote) {
        int updated = jdbc.update("""
                UPDATE payrolls
                SET adjustment_amount = ?, adjustment_note = ?
                WHERE payroll_id = ? AND status = 'DRAFT'
                """, adjustmentAmount, adjustmentNote, payrollId);
        if (updated == 0) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Không thể điều chỉnh phiếu lương đã chốt (FINALIZED).");
        }
    }

    public void finalizePayroll(Long payrollId, Long adminUserId) {
        int updated = jdbc.update("""
                UPDATE payrolls SET status = 'FINALIZED', finalized_by = ?, finalized_at = UTC_TIMESTAMP()
                WHERE payroll_id = ? AND status = 'DRAFT'
                """, adminUserId, payrollId);
        if (updated == 0) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Phiếu lương không tồn tại hoặc đã được chốt trước đó.");
        }
    }

    public LocalDate today() {
        return clock.today();
    }
}
