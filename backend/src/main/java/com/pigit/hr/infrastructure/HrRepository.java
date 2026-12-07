package com.pigit.hr.infrastructure;

import com.pigit.hr.web.dto.response.PayrollItemResponse;
import com.pigit.hr.web.dto.response.ShipperTripItemResponse;
import com.pigit.hr.web.dto.response.StaffOptionResponse;
import com.pigit.hr.web.dto.response.TimesheetItemResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

@Repository
public class HrRepository {

    private static final String PAYROLL_SELECT = """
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
            """;

    private static final String TIMESHEET_SELECT = """
            SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                   ts.hours_worked, ts.overtime_hours, ts.note,
                   u.full_name AS emp_name, COALESCE(f.farm_name, 'Cửa hàng chính') AS farm_name
            FROM timesheets ts
            JOIN users u ON u.user_id = ts.user_id
            LEFT JOIN farms f ON f.farm_id = ts.farm_id
            """;

    private static final String SHIPPER_TRIP_SELECT = """
            SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                   u.full_name AS shipper_name,
                   (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
            FROM trips t JOIN users u ON u.user_id = t.shipper_id
            """;

    private final JdbcTemplate jdbc;

    public HrRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PayrollItemResponse> listAllPayrolls() {
        return jdbc.query(
                PAYROLL_SELECT + " ORDER BY p.payroll_id ASC",
                (rs, rowNum) -> mapPayroll(rs)
        );
    }

    public List<PayrollItemResponse> listPayrollsForUser(Long userId) {
        return jdbc.query(
                PAYROLL_SELECT + " WHERE p.user_id = ?",
                (rs, rowNum) -> mapPayroll(rs),
                userId
        );
    }

    public List<TimesheetItemResponse> listRecentTimesheets() {
        return jdbc.query(
                TIMESHEET_SELECT + " ORDER BY ts.work_date DESC, ts.timesheet_id DESC LIMIT 30",
                (rs, rowNum) -> mapTimesheet(rs)
        );
    }

    public List<TimesheetItemResponse> listRecentTimesheetsForUser(Long userId) {
        return jdbc.query(
                TIMESHEET_SELECT + " WHERE ts.user_id = ? ORDER BY ts.work_date DESC LIMIT 30",
                (rs, rowNum) -> mapTimesheet(rs),
                userId
        );
    }

    // TODO(shipping): shipper trip rows belong in shipping read model; temporary JDBC for HR overview UI.
    public List<ShipperTripItemResponse> listAllShipperTrips() {
        return jdbc.query(
                SHIPPER_TRIP_SELECT + " ORDER BY t.trip_id DESC",
                (rs, rowNum) -> mapShipperTrip(rs)
        );
    }

    public List<ShipperTripItemResponse> listShipperTripsForUser(Long userId) {
        return jdbc.query(
                SHIPPER_TRIP_SELECT + " WHERE t.shipper_id = ? ORDER BY t.trip_id DESC",
                (rs, rowNum) -> mapShipperTrip(rs),
                userId
        );
    }

    public List<StaffOptionResponse> listStaffOptions() {
        return jdbc.query("""
                SELECT u.user_id, u.full_name, r.role_name
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE r.role_code IN ('SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF') AND u.is_active = TRUE
                """, (rs, rowNum) -> new StaffOptionResponse(
                rs.getLong("user_id"),
                rs.getString("full_name"),
                rs.getString("role_name")
        ));
    }

    private PayrollItemResponse mapPayroll(ResultSet rs) throws SQLException {
        return new PayrollItemResponse(
                rs.getLong("payroll_id"),
                rs.getLong("user_id"),
                rs.getInt("pay_year"),
                rs.getInt("pay_month"),
                rs.getBigDecimal("total_work_days"),
                rs.getBigDecimal("total_hours"),
                rs.getBigDecimal("total_overtime_hours"),
                rs.getLong("calculated_amount"),
                rs.getLong("adjustment_amount"),
                rs.getString("adjustment_note"),
                rs.getLong("final_amount"),
                rs.getString("status"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("role_name"),
                rs.getString("salary_type"),
                rs.getLong("base_rate"),
                toLocalDate(rs.getDate("effective_from")),
                rs.getLong("farm_count"),
                rs.getString("assigned_farms")
        );
    }

    private TimesheetItemResponse mapTimesheet(ResultSet rs) throws SQLException {
        return new TimesheetItemResponse(
                rs.getLong("timesheet_id"),
                rs.getLong("user_id"),
                toLocalDate(rs.getDate("work_date")),
                rs.getBoolean("morning_worked"),
                rs.getBoolean("afternoon_worked"),
                rs.getBigDecimal("hours_worked"),
                rs.getBigDecimal("overtime_hours"),
                rs.getString("note"),
                rs.getString("emp_name"),
                rs.getString("farm_name")
        );
    }

    private ShipperTripItemResponse mapShipperTrip(ResultSet rs) throws SQLException {
        return new ShipperTripItemResponse(
                rs.getLong("trip_id"),
                rs.getString("trip_code"),
                toLocalDate(rs.getDate("trip_date")),
                rs.getString("trip_status"),
                rs.getLong("payment_amount"),
                rs.getString("payment_status"),
                rs.getString("shipper_name"),
                rs.getLong("stop_count")
        );
    }

    private static LocalDate toLocalDate(Date date) {
        return date != null ? date.toLocalDate() : null;
    }
}
