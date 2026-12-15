package com.pigit.hr.application;

import com.pigit.hr.infrastructure.HrRepository;
import com.pigit.hr.salary.SalaryCalculatorResolver;
import com.pigit.hr.salary.SalaryInput;
import com.pigit.hr.web.dto.HrDtos.*;
import com.pigit.farm.FarmApi;
import com.pigit.shared.web.jdbc.JdbcRows;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.reporting.ReportingApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shipping.ShippingApi;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HrService {

    private static final Set<String> SALARY_ELIGIBLE_ROLES = Set.of("SENIOR_STAFF", "COMPANY_STAFF", "FARM_STAFF");
    private static final Set<String> SALARY_TYPES = Set.of("FIXED_DAILY", "HOURLY");
    private static final Set<String> BLOCKED_SALARY_ROLES = Set.of("ADMIN", "SHIPPER", "CUSTOMER");

    private final HrRepository hrRepository;
    private final IdentityApi identityApi;
    private final ShippingApi shippingApi;
    private final FarmApi farmApi;
    private final ReportingApi reportingApi;
    private final SalaryCalculatorResolver salaryCalculatorResolver;

    public HrService(
            HrRepository hrRepository,
            IdentityApi identityApi,
            ShippingApi shippingApi,
            FarmApi farmApi,
            ReportingApi reportingApi,
            SalaryCalculatorResolver salaryCalculatorResolver
    ) {
        this.hrRepository = hrRepository;
        this.identityApi = identityApi;
        this.shippingApi = shippingApi;
        this.farmApi = farmApi;
        this.reportingApi = reportingApi;
        this.salaryCalculatorResolver = salaryCalculatorResolver;
    }

    @SuppressWarnings("unchecked")
    public HrOverviewResponse overview(UserPrincipal principal) {
        if ("ADMIN".equals(principal.roleCode())) {
            Map<String, Object> overview = new LinkedHashMap<>(reportingApi.hrOverview());
            return toOverviewResponse(
                    (List<Map<String, Object>>) overview.get("payrolls"),
                    (List<Map<String, Object>>) overview.get("timesheets"),
                    (List<Map<String, Object>>) overview.get("shipperTrips"),
                    (List<Map<String, Object>>) overview.get("salaryConfigs"),
                    mergeStaffOptions()
            );
        }

        List<Map<String, Object>> staffOptions = List.of(selfStaffOption(principal));

        if ("SHIPPER".equals(principal.roleCode())) {
            return toOverviewResponse(
                    List.of(),
                    List.of(),
                    enrichShipperTrips(shippingApi.listTripsForShipper(principal.userId())),
                    List.of(),
                    staffOptions
            );
        }

        return toOverviewResponse(
                enrichPayrolls(hrRepository.listPayrollsForUser(principal.userId())),
                enrichTimesheets(hrRepository.listRecentTimesheetsForUser(principal.userId())),
                List.of(),
                enrichSalaryConfigs(hrRepository.listSalaryConfigsBasicForUser(principal.userId())),
                staffOptions
        );
    }

    // ---- Salary configs ----

    public List<JsonNode> listSalaryConfigs() {
        return JdbcRows.asJsonNodes(enrichSalaryConfigs(hrRepository.listSalaryConfigsBasic()));
    }

    @Transactional
    public SalaryConfigCreateResponse createSalaryConfig(Long adminUserId, SalaryConfigRequest req, String ip) {
        IdentityApi.UserView user = identityApi.findUser(req.userId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhân viên #" + req.userId()));
        if (!user.active()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Tài khoản nhân viên đã bị khóa.");
        }
        if (BLOCKED_SALARY_ROLES.contains(user.roleCode()) || !SALARY_ELIGIBLE_ROLES.contains(user.roleCode())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Không được tạo cấu hình lương cho vai trò " + user.roleCode()
                            + " (chặn tuyệt đối ADMIN và SHIPPER).");
        }

        String salaryType = req.salaryType().trim().toUpperCase();
        if (!SALARY_TYPES.contains(salaryType)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Loại lương phải là FIXED_DAILY hoặc HOURLY.");
        }

        LocalDate effectiveFrom = req.effectiveFrom();
        double overtimeMultiplier = req.overtimeMultiplier() != null ? req.overtimeMultiplier() : 1.50;
        double standardHours = req.standardHoursPerDay() != null ? req.standardHoursPerDay() : 8.00;

        // Auto-close previous open config the day before new effective_from
        hrRepository.findOpenConfigForUpdate(req.userId()).ifPresent(open -> {
            LocalDate openFrom = toLocalDate(open.get("effective_from"));
            if (!effectiveFrom.isAfter(openFrom)) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Ngày hiệu lực mới phải sau ngày hiệu lực của cấu hình đang mở (" + openFrom + ").");
            }
            LocalDate closeDate = effectiveFrom.minusDays(1);
            hrRepository.closeConfig(((Number) open.get("config_id")).longValue(), closeDate);
        });

        Long configId = hrRepository.insertSalaryConfig(
                req.userId(), salaryType, req.baseRate(), overtimeMultiplier, standardHours, effectiveFrom, adminUserId
        );
        identityApi.audit(adminUserId, "CREATE_SALARY_CONFIG", "salary_configs", configId, ip);
        return new SalaryConfigCreateResponse(
                configId,
                req.userId(),
                salaryType,
                effectiveFrom.toString(),
                "Đã tạo cấu hình lương mới và đóng cấu hình cũ (nếu có)."
        );
    }

    @Transactional
    public ConfigIdMessageResponse deleteSalaryConfig(Long adminUserId, Long configId, String ip) {
        Map<String, Object> config = hrRepository.findSalaryConfig(configId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy cấu hình lương #" + configId));
        if (config.get("effective_to") == null) {
            // Closing via delete of open config is not allowed — force create a new one instead
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Không thể xóa cấu hình đang hiệu lực. Hãy tạo cấu hình mới để tự động đóng cấu hình cũ.");
        }
        hrRepository.deleteDraftSalaryConfig(configId);
        identityApi.audit(adminUserId, "DELETE_SALARY_CONFIG", "salary_configs", configId, ip);
        return new ConfigIdMessageResponse(configId, "Đã xóa cấu hình lương lịch sử (chưa dùng trong bảng lương).");
    }

    // ---- Timesheets ----

    @Transactional
    public TimesheetRecordedResponse recordTimesheet(UserPrincipal principal, TimesheetRequest req, String ip) {
        Long targetUserId = "ADMIN".equals(principal.roleCode()) && req.userId() != null
                ? req.userId()
                : principal.userId();

        IdentityApi.UserView target = identityApi.findUser(targetUserId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhân viên #" + targetUserId));
        if (!SALARY_ELIGIBLE_ROLES.contains(target.roleCode())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Chỉ được chấm công cho nhân viên SENIOR_STAFF / COMPANY_STAFF / FARM_STAFF.");
        }
        if (!"ADMIN".equals(principal.roleCode()) && !targetUserId.equals(principal.userId())) {
            throw BusinessException.forbidden("Bạn chỉ được chấm công cho chính mình.");
        }

        LocalDate workDate = req.workDate() != null ? req.workDate() : hrRepository.today();
        boolean morning = Boolean.TRUE.equals(req.morning());
        boolean afternoon = Boolean.TRUE.equals(req.afternoon());
        double otHours = req.otHours() != null ? req.otHours() : 0.0;
        if (otHours < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số giờ tăng ca không được âm.");
        }

        // Resolve salary type to validate hours_worked for HOURLY
        Map<String, Object> config = hrRepository.findConfigEffectiveOn(targetUserId, workDate)
                .orElse(null);
        String salaryType = config != null ? String.valueOf(config.get("salary_type")) : null;

        Double hoursWorked;
        if ("HOURLY".equals(salaryType)) {
            if (req.hoursWorked() == null || req.hoursWorked() < 0) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Nhân viên lương theo giờ bắt buộc nhập hoursWorked >= 0.");
            }
            hoursWorked = req.hoursWorked();
            if (!morning && !afternoon && hoursWorked > 0) {
                morning = hoursWorked >= 4;
                afternoon = hoursWorked >= 8;
            }
        } else {
            hoursWorked = req.hoursWorked();
            if (hoursWorked == null) {
                hoursWorked = (morning ? 4.0 : 0.0) + (afternoon ? 4.0 : 0.0);
            }
        }

        if (!morning && !afternoon && (hoursWorked == null || hoursWorked <= 0) && otHours <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Cần ghi nhận ít nhất buổi sáng/chiều, số giờ làm hoặc giờ tăng ca.");
        }

        String note = req.note() != null && !req.note().isBlank() ? req.note().trim() : null;
        hrRepository.upsertTimesheet(
                targetUserId, workDate, morning, afternoon, hoursWorked, otHours, req.farmId(), note, principal.userId()
        );
        identityApi.audit(principal.userId(), "RECORD_TIMESHEET", "timesheets", targetUserId, ip);
        return new TimesheetRecordedResponse(
                targetUserId,
                workDate.toString(),
                "Đã lưu chấm công ngày " + workDate + " thành công!"
        );
    }

    // ---- Payroll generation / adjust / finalize ----

    @Transactional
    public GeneratePayrollsResponse generatePayrolls(Long adminUserId, GeneratePayrollRequest req, String ip) {
        List<Long> userIds = req.userId() != null
                ? List.of(req.userId())
                : hrRepository.listEligiblePayrollUserIds();

        if (userIds.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Không có nhân viên nào có cấu hình lương để sinh bảng lương.");
        }

        LocalDate periodEnd = LocalDate.of(req.payYear(), req.payMonth(), 1)
                .withDayOfMonth(LocalDate.of(req.payYear(), req.payMonth(), 1).lengthOfMonth());

        List<GeneratedPayrollLine> created = new ArrayList<>();
        for (Long userId : userIds) {
            Map<String, Object> config = hrRepository.findConfigEffectiveOn(userId, periodEnd)
                    .orElseThrow(() -> BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                            "Nhân viên #" + userId + " chưa có cấu hình lương hiệu lực trong tháng "
                                    + req.payMonth() + "/" + req.payYear()));

            OptionalPayroll existing = findExisting(userId, req.payYear(), req.payMonth());
            if (existing != null && "FINALIZED".equals(existing.status())) {
                continue; // skip already finalized
            }

            Map<String, Object> agg = hrRepository.aggregateTimesheetForMonth(userId, req.payYear(), req.payMonth());
            double totalWorkDays = ((Number) agg.get("total_work_days")).doubleValue();
            double totalHours = ((Number) agg.get("total_hours")).doubleValue();
            double totalOt = ((Number) agg.get("total_overtime_hours")).doubleValue();

            String salaryType = String.valueOf(config.get("salary_type"));
            long baseRate = ((Number) config.get("base_rate")).longValue();
            double overtimeMultiplier = ((Number) config.get("overtime_multiplier")).doubleValue();
            double standardHours = ((Number) config.get("standard_hours_per_day")).doubleValue();
            Long configId = ((Number) config.get("config_id")).longValue();

            long calculated = salaryCalculatorResolver.resolve(salaryType).calculate(
                    new SalaryInput(totalWorkDays, totalHours, totalOt, baseRate, overtimeMultiplier, standardHours)
            );

            Long payrollId;
            if (existing != null) {
                hrRepository.recalculatePayroll(existing.payrollId(), configId, totalWorkDays, totalHours, totalOt, calculated);
                payrollId = existing.payrollId();
            } else {
                payrollId = hrRepository.insertPayroll(
                        userId, req.payYear(), req.payMonth(), configId,
                        totalWorkDays, totalHours, totalOt, calculated
                );
            }

            created.add(new GeneratedPayrollLine(
                    payrollId,
                    userId,
                    calculated,
                    totalWorkDays,
                    totalHours
            ));
        }

        identityApi.audit(adminUserId, "GENERATE_PAYROLLS", "payrolls", (long) req.payYear() * 100 + req.payMonth(), ip);
        return new GeneratePayrollsResponse(
                req.payYear(),
                req.payMonth(),
                created.size(),
                created,
                "Đã sinh/tính " + created.size() + " phiếu lương tháng " + req.payMonth() + "/" + req.payYear()
        );
    }

    @Transactional
    public PayrollAdjustResponse adjustPayroll(Long adminUserId, Long payrollId, AdjustPayrollRequest req, String ip) {
        Map<String, Object> payroll = hrRepository.findPayrollForUpdate(payrollId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu lương #" + payrollId));
        if ("FINALIZED".equals(String.valueOf(payroll.get("status")))) {
            throw BusinessException.conflict(ErrorCode.CONFLICT, "Không thể sửa phiếu lương đã chốt (FINALIZED).");
        }
        String note = req.adjustmentNote() != null && !req.adjustmentNote().isBlank()
                ? req.adjustmentNote().trim() : null;
        hrRepository.adjustPayroll(payrollId, req.adjustmentAmount(), note);
        identityApi.audit(adminUserId, "ADJUST_PAYROLL", "payrolls", payrollId, ip);
        return new PayrollAdjustResponse(payrollId, req.adjustmentAmount(), "Đã cập nhật điều chỉnh lương thành công.");
    }

    @Transactional
    public PayrollIdMessageResponse finalizePayroll(Long adminUserId, Long payrollId, String ip) {
        hrRepository.finalizePayroll(payrollId, adminUserId);
        identityApi.audit(adminUserId, "FINALIZE_PAYROLL", "payrolls", payrollId, ip);
        return new PayrollIdMessageResponse(payrollId, "Đã chốt phiếu lương tháng thành công!");
    }

    public PayShipperTripResponse payShipperTrip(Long adminUserId, Long tripId, Long paymentAmount, String ip) {
        Map<String, Object> paid = shippingApi.payShipperTrip(adminUserId, tripId, paymentAmount, ip);
        return new PayShipperTripResponse(
                longObj(paid.get("tripId")),
                (String) paid.get("tripCode"),
                longObj(paid.get("paymentAmount")),
                (String) paid.get("paymentStatus"),
                (String) paid.get("message")
        );
    }

    private static HrOverviewResponse toOverviewResponse(
            List<Map<String, Object>> payrolls,
            List<Map<String, Object>> timesheets,
            List<Map<String, Object>> shipperTrips,
            List<Map<String, Object>> salaryConfigs,
            List<Map<String, Object>> staffOptions
    ) {
        return new HrOverviewResponse(
                JdbcRows.asJsonNodes(payrolls),
                JdbcRows.asJsonNodes(timesheets),
                JdbcRows.asJsonNodes(shipperTrips),
                JdbcRows.asJsonNodes(salaryConfigs),
                JdbcRows.asJsonNodes(staffOptions)
        );
    }

    private static Long longObj(Object value) {
        if (value == null) {
            return null;
        }
        return ((Number) value).longValue();
    }

    public long previewCalculatedAmount(String salaryType, SalaryInput input) {
        return salaryCalculatorResolver.resolve(salaryType).calculate(input);
    }

    private OptionalPayroll findExisting(Long userId, int year, int month) {
        return hrRepository.findPayrollId(userId, year, month)
                .flatMap(hrRepository::findPayroll)
                .map(p -> new OptionalPayroll(
                        ((Number) p.get("payroll_id")).longValue(),
                        String.valueOf(p.get("status"))
                ))
                .orElse(null);
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof java.sql.Date sd) {
            return sd.toLocalDate();
        }
        return LocalDate.parse(String.valueOf(value));
    }

    private record OptionalPayroll(Long payrollId, String status) {
    }

    private List<Map<String, Object>> mergeStaffOptions() {
        List<Map<String, Object>> options = new ArrayList<>();
        for (String role : List.of("SENIOR_STAFF", "COMPANY_STAFF", "FARM_STAFF")) {
            for (IdentityApi.UserView u : identityApi.listUsersByRole(role)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("user_id", u.userId());
                row.put("full_name", u.fullName());
                row.put("role_name", u.roleName());
                row.put("role_code", u.roleCode());
                options.add(row);
            }
        }
        return options;
    }

    private static Map<String, Object> selfStaffOption(UserPrincipal principal) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("user_id", principal.userId());
        row.put("full_name", principal.fullName());
        row.put("role_name", principal.roleName());
        return row;
    }

    private List<Map<String, Object>> enrichPayrolls(List<Map<String, Object>> rows) {
        Set<Long> userIds = rows.stream()
                .map(r -> ((Number) r.get("user_id")).longValue())
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);
        for (Map<String, Object> row : rows) {
            Long userId = ((Number) row.get("user_id")).longValue();
            IdentityApi.UserView user = users.get(userId);
            if (user != null) {
                row.put("full_name", user.fullName());
                row.put("phone", user.phone());
                row.put("role_name", user.roleName());
            }
            List<String> farmNames = farmApi.listFarmNamesForUser(userId);
            row.put("farm_count", farmNames.size());
            row.put("assigned_farms", farmNames.isEmpty() ? null : String.join(", ", farmNames));
        }
        return rows;
    }

    private List<Map<String, Object>> enrichTimesheets(List<Map<String, Object>> rows) {
        Set<Long> userIds = new HashSet<>();
        for (Map<String, Object> row : rows) {
            userIds.add(((Number) row.get("user_id")).longValue());
        }
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);
        for (Map<String, Object> row : rows) {
            IdentityApi.UserView user = users.get(((Number) row.get("user_id")).longValue());
            if (user != null) {
                row.put("emp_name", user.fullName());
            }
            row.put("farm_name", resolveFarmName(row.get("farm_id")));
        }
        return rows;
    }

    private List<Map<String, Object>> enrichSalaryConfigs(List<Map<String, Object>> rows) {
        Set<Long> userIds = rows.stream()
                .map(r -> ((Number) r.get("user_id")).longValue())
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);
        for (Map<String, Object> row : rows) {
            IdentityApi.UserView user = users.get(((Number) row.get("user_id")).longValue());
            if (user != null) {
                row.put("full_name", user.fullName());
                row.put("role_code", user.roleCode());
                row.put("role_name", user.roleName());
            }
        }
        return rows;
    }

    private List<Map<String, Object>> enrichShipperTrips(List<ShippingApi.TripView> trips) {
        Set<Long> shipperIds = trips.stream()
                .map(ShippingApi.TripView::shipperId)
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, IdentityApi.UserView> shippers = identityApi.findUsersByIds(shipperIds);
        List<Map<String, Object>> result = new ArrayList<>();
        for (ShippingApi.TripView trip : trips) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("trip_id", trip.tripId());
            row.put("trip_code", trip.tripCode());
            row.put("trip_date", trip.tripDate());
            row.put("trip_status", trip.tripStatus());
            row.put("payment_amount", trip.paymentAmount());
            row.put("payment_status", trip.paymentStatus());
            row.put("stop_count", trip.stopCount());
            IdentityApi.UserView shipper = shippers.get(trip.shipperId());
            row.put("shipper_name", shipper != null ? shipper.fullName() : null);
            result.add(row);
        }
        return result;
    }

    private String resolveFarmName(Object farmId) {
        if (farmId == null) {
            return "Cửa hàng chính";
        }
        return farmApi.findFarm(((Number) farmId).longValue())
                .map(FarmApi.FarmView::farmName)
                .orElse("Cửa hàng chính");
    }
}
