package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hr")
public class HrController {

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public HrController(JdbcTemplate jdbc, AuditService auditService) {
        this.jdbc = jdbc;
        this.auditService = auditService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF','SHIPPER')")
    public Map<String, Object> overview(@AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.roleCode());
        boolean isShipper = "SHIPPER".equals(principal.roleCode());

        List<Map<String, Object>> payrolls = isShipper
                ? List.of()
                : (isAdmin
                ? jdbc.queryForList("""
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
                """)
                : jdbc.queryForList("""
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
                """, principal.userId()));

        List<Map<String, Object>> timesheets = isShipper
                ? List.of()
                : (isAdmin
                ? jdbc.queryForList("""
                    SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                           ts.hours_worked, ts.overtime_hours, ts.note,
                           u.full_name AS emp_name, COALESCE(f.farm_name, 'Cửa hàng chính') AS farm_name
                    FROM timesheets ts
                    JOIN users u ON u.user_id = ts.user_id
                    LEFT JOIN farms f ON f.farm_id = ts.farm_id
                    ORDER BY ts.work_date DESC, ts.timesheet_id DESC
                    LIMIT 30
                """)
                : jdbc.queryForList("""
                    SELECT ts.timesheet_id, ts.user_id, ts.work_date, ts.morning_worked, ts.afternoon_worked,
                           ts.hours_worked, ts.overtime_hours, ts.note,
                           u.full_name AS emp_name, COALESCE(f.farm_name, 'Cửa hàng chính') AS farm_name
                    FROM timesheets ts
                    JOIN users u ON u.user_id = ts.user_id
                    LEFT JOIN farms f ON f.farm_id = ts.farm_id
                    WHERE ts.user_id = ?
                    ORDER BY ts.work_date DESC
                    LIMIT 30
                """, principal.userId()));

        List<Map<String, Object>> shipperTrips = isAdmin
                ? jdbc.queryForList("""
                    SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                           u.full_name AS shipper_name,
                           (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                    FROM trips t JOIN users u ON u.user_id = t.shipper_id
                    ORDER BY t.trip_id DESC
                """)
                : (isShipper
                ? jdbc.queryForList("""
                    SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                           u.full_name AS shipper_name,
                           (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                    FROM trips t JOIN users u ON u.user_id = t.shipper_id
                    WHERE t.shipper_id = ?
                    ORDER BY t.trip_id DESC
                """, principal.userId())
                : List.of());

        List<Map<String, Object>> staffOptions = isAdmin
                ? jdbc.queryForList("""
                    SELECT u.user_id, u.full_name, r.role_name
                    FROM users u JOIN roles r ON r.role_id = u.role_id
                    WHERE r.role_code IN ('SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF') AND u.is_active = TRUE
                """)
                : List.of(Map.of("user_id", principal.userId(), "full_name", principal.fullName(), "role_name", principal.roleName()));

        return Map.of(
                "payrolls", payrolls,
                "timesheets", timesheets,
                "shipperTrips", shipperTrips,
                "staffOptions", staffOptions
        );
    }

    @PostMapping("/timesheets")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public Map<String, Object> recordTimesheet(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long targetUserId = "ADMIN".equals(principal.roleCode()) && body.get("userId") != null
                ? ((Number) body.get("userId")).longValue()
                : principal.userId();
        boolean morning = Boolean.TRUE.equals(body.get("morning"));
        boolean afternoon = Boolean.TRUE.equals(body.get("afternoon"));
        double otHours = body.get("otHours") != null ? ((Number) body.get("otHours")).doubleValue() : 0.0;
        Long farmId = body.get("farmId") != null && !String.valueOf(body.get("farmId")).isBlank()
                ? ((Number) body.get("farmId")).longValue()
                : null;
        String note = String.valueOf(body.getOrDefault("note", "")).trim();
        double hours = (morning ? 4.0 : 0.0) + (afternoon ? 4.0 : 0.0);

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
        """, targetUserId, LocalDate.now(), morning, afternoon, hours, otHours, farmId, note, principal.userId());

        auditService.log(principal.userId(), "RECORD_TIMESHEET", "timesheets", targetUserId, request.getRemoteAddr());
        return Map.of("message", "Đã lưu chấm công hôm nay thành công!");
    }

    @PostMapping("/payrolls/{id}/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> finalizePayroll(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        jdbc.update("""
            UPDATE payrolls SET status = 'FINALIZED', finalized_by = ?, finalized_at = UTC_TIMESTAMP()
            WHERE payroll_id = ?
        """, admin.userId(), id);
        auditService.log(admin.userId(), "FINALIZE_PAYROLL", "payrolls", id, request.getRemoteAddr());
        return Map.of("message", "Đã chốt phiếu lương tháng thành công!");
    }

    @PostMapping("/trips/{tripId}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> payShipperTrip(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long tripId,
            HttpServletRequest request
    ) {
        jdbc.update("""
            UPDATE trips
            SET payment_status = 'PAID', paid_at = UTC_TIMESTAMP(), paid_by = ?,
                payment_amount = COALESCE(payment_amount, 400000)
            WHERE trip_id = ?
        """, admin.userId(), tripId);
        auditService.log(admin.userId(), "PAY_SHIPPER_TRIP", "trips", tripId, request.getRemoteAddr());
        return Map.of("message", "Đã xác nhận thanh toán tiền chuyến cho tài xế!");
    }
}
