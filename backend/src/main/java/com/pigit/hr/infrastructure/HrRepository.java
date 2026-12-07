package com.pigit.hr.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class HrRepository {

    private final JdbcTemplate jdbc;

    public HrRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> listAllPayrolls() {
        return jdbc.queryForList("""
                SELECT p.payroll_id, p.user_id, p.pay_year, p.pay_month,
                       p.total_work_days, p.total_hours, p.total_overtime_hours,
                       p.calculated_amount, p.adjustment_amount, p.adjustment_note, p.final_amount, p.status,
                       u.full_name, u.phone, r.role_name,
                       sc.salary_type, sc.base_rate, sc.effective_from,
                       (SELECT COUNT(*) FROM employee_farms ef WHERE ef.user_id = u.user_id) AS farm_count,
                       (SELECT GROUP_CONCAT(f.farm_name SEPARATOR ', ') FROM employee_farms ef JOIN farms f ON f.farm_id = ef.farm_id WHERE ef.user_id = u.user_id) AS assigned_farms
                FROM payrolls p
                JOIN users u ON u.user_id = p.user_id
                JOIN roles r ON r.role_id = u.role_id
                JOIN salary_configs sc ON sc.config_id = p.salary_config_id
                ORDER BY p.payroll_id ASC
                """);
    }

    public List<Map<String, Object>> listPayrollsForUser(Long userId) {
        return jdbc.queryForList("""
                SELECT p.payroll_id, p.user_id, p.pay_year, p.pay_month,
                       p.total_work_days, p.total_hours, p.total_overtime_hours,
                       p.calculated_amount, p.adjustment_amount, p.adjustment_note, p.final_amount, p.status,
                       u.full_name, u.phone, r.role_name,
                       sc.salary_type, sc.base_rate, sc.effective_from,
                       (SELECT COUNT(*) FROM employee_farms ef WHERE ef.user_id = u.user_id) AS farm_count,
                       (SELECT GROUP_CONCAT(f.farm_name SEPARATOR ', ') FROM employee_farms ef JOIN farms f ON f.farm_id = ef.farm_id WHERE ef.user_id = u.user_id) AS assigned_farms
                FROM payrolls p
                JOIN users u ON u.user_id = p.user_id
                JOIN roles r ON r.role_id = u.role_id
                JOIN salary_configs sc ON sc.config_id = p.salary_config_id
                WHERE p.user_id = ?
                """, userId);
    }

    public List<Map<String, Object>> listRecentTimesheets() {
        return jdbc.queryForList("""
                SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                       ts.hours_worked, ts.overtime_hours, ts.note,
                       u.full_name AS emp_name, COALESCE(f.farm_name, 'Cửa hàng chính') AS farm_name
                FROM timesheets ts
                JOIN users u ON u.user_id = ts.user_id
                LEFT JOIN farms f ON f.farm_id = ts.farm_id
                ORDER BY ts.work_date DESC, ts.timesheet_id DESC
                LIMIT 30
                """);
    }

    public List<Map<String, Object>> listRecentTimesheetsForUser(Long userId) {
        return jdbc.queryForList("""
                SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                       ts.hours_worked, ts.overtime_hours, ts.note,
                       u.full_name AS emp_name, COALESCE(f.farm_name, 'Cửa hàng chính') AS farm_name
                FROM timesheets ts
                JOIN users u ON u.user_id = ts.user_id
                LEFT JOIN farms f ON f.farm_id = ts.farm_id
                WHERE ts.user_id = ?
                ORDER BY ts.work_date DESC
                LIMIT 30
                """, userId);
    }

    // TODO(shipping): shipper trip rows belong in shipping read model; temporary JDBC for HR overview UI.
    public List<Map<String, Object>> listAllShipperTrips() {
        return jdbc.queryForList("""
                SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                       u.full_name AS shipper_name,
                       (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                FROM trips t JOIN users u ON u.user_id = t.shipper_id
                ORDER BY t.trip_id DESC
                """);
    }

    public List<Map<String, Object>> listShipperTripsForUser(Long userId) {
        return jdbc.queryForList("""
                SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                       u.full_name AS shipper_name,
                       (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                FROM trips t JOIN users u ON u.user_id = t.shipper_id
                WHERE t.shipper_id = ?
                ORDER BY t.trip_id DESC
                """, userId);
    }

    public List<Map<String, Object>> listStaffOptions() {
        return jdbc.queryForList("""
                SELECT u.user_id, u.full_name, r.role_name
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE r.role_code IN ('SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF') AND u.is_active = TRUE
                """);
    }

    public void upsertTimesheet(
            Long targetUserId,
            boolean morning,
            boolean afternoon,
            double hours,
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
                """, targetUserId, LocalDate.now(), morning, afternoon, hours, otHours, farmId, note, recordedBy);
    }

    public void finalizePayroll(Long payrollId, Long adminUserId) {
        jdbc.update("""
                UPDATE payrolls SET status = 'FINALIZED', finalized_by = ?, finalized_at = UTC_TIMESTAMP()
                WHERE payroll_id = ?
                """, adminUserId, payrollId);
    }
}