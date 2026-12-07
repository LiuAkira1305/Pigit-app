package com.pigit.hr.application;

import com.pigit.hr.infrastructure.HrRepository;
import com.pigit.hr.salary.SalaryCalculatorResolver;
import com.pigit.hr.salary.SalaryInput;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.shipping.ShippingApi;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class HrService {

    private final HrRepository hrRepository;
    private final IdentityApi identityApi;
    private final ShippingApi shippingApi;
    private final SalaryCalculatorResolver salaryCalculatorResolver;

    public HrService(
            HrRepository hrRepository,
            IdentityApi identityApi,
            ShippingApi shippingApi,
            SalaryCalculatorResolver salaryCalculatorResolver
    ) {
        this.hrRepository = hrRepository;
        this.identityApi = identityApi;
        this.shippingApi = shippingApi;
        this.salaryCalculatorResolver = salaryCalculatorResolver;
    }

    public Map<String, Object> overview(UserPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.roleCode());
        boolean isShipper = "SHIPPER".equals(principal.roleCode());

        List<Map<String, Object>> payrolls = isShipper
                ? List.of()
                : (isAdmin ? hrRepository.listAllPayrolls() : hrRepository.listPayrollsForUser(principal.userId()));

        List<Map<String, Object>> timesheets = isShipper
                ? List.of()
                : (isAdmin
                ? hrRepository.listRecentTimesheets()
                : hrRepository.listRecentTimesheetsForUser(principal.userId()));

        List<Map<String, Object>> shipperTrips = isAdmin
                ? hrRepository.listAllShipperTrips()
                : (isShipper ? hrRepository.listShipperTripsForUser(principal.userId()) : List.of());

        List<Map<String, Object>> staffOptions = isAdmin
                ? hrRepository.listStaffOptions()
                : List.of(Map.of(
                "user_id", principal.userId(),
                "full_name", principal.fullName(),
                "role_name", principal.roleName()
        ));

        return Map.of(
                "payrolls", payrolls,
                "timesheets", timesheets,
                "shipperTrips", shipperTrips,
                "staffOptions", staffOptions
        );
    }

    public Map<String, Object> recordTimesheet(
            UserPrincipal principal,
            Long targetUserId,
            boolean morning,
            boolean afternoon,
            double otHours,
            Long farmId,
            String note,
            String ip
    ) {
        double hours = (morning ? 4.0 : 0.0) + (afternoon ? 4.0 : 0.0);
        hrRepository.upsertTimesheet(targetUserId, morning, afternoon, hours, otHours, farmId, note, principal.userId());
        identityApi.audit(principal.userId(), "RECORD_TIMESHEET", "timesheets", targetUserId, ip);
        return Map.of("message", "Đã lưu chấm công hôm nay thành công!");
    }

    public Map<String, Object> finalizePayroll(Long adminUserId, Long payrollId, String ip) {
        hrRepository.finalizePayroll(payrollId, adminUserId);
        identityApi.audit(adminUserId, "FINALIZE_PAYROLL", "payrolls", payrollId, ip);
        return Map.of("message", "Đã chốt phiếu lương tháng thành công!");
    }

    public Map<String, Object> payShipperTrip(Long adminUserId, Long tripId, String ip) {
        shippingApi.payShipperTrip(adminUserId, tripId, ip);
        return Map.of("message", "Đã xác nhận thanh toán tiền chuyến cho tài xế!");
    }

    public long previewCalculatedAmount(String salaryType, SalaryInput input) {
        return salaryCalculatorResolver.resolve(salaryType).calculate(input);
    }
}