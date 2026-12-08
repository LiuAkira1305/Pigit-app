package com.pigit.hr.application;

import com.pigit.hr.domain.Payroll;
import com.pigit.hr.domain.Timesheet;
import com.pigit.hr.infrastructure.HrRepository;
import com.pigit.hr.infrastructure.PayrollJpaRepository;
import com.pigit.hr.infrastructure.TimesheetJpaRepository;
import com.pigit.hr.salary.SalaryCalculatorResolver;
import com.pigit.hr.salary.SalaryInput;
import com.pigit.hr.web.dto.request.RecordTimesheetRequest;
import com.pigit.hr.web.dto.response.HrActionResponse;
import com.pigit.hr.web.dto.response.HrOverviewResponse;
import com.pigit.hr.web.dto.response.PayrollItemResponse;
import com.pigit.hr.web.dto.response.ShipperTripItemResponse;
import com.pigit.hr.web.dto.response.StaffOptionResponse;
import com.pigit.hr.web.dto.response.TimesheetItemResponse;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.shipping.ShippingApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class HrService {

    private final HrRepository hrRepository;
    private final TimesheetJpaRepository timesheetJpaRepository;
    private final PayrollJpaRepository payrollJpaRepository;
    private final IdentityApi identityApi;
    private final ShippingApi shippingApi;
    private final SalaryCalculatorResolver salaryCalculatorResolver;

    public HrService(
            HrRepository hrRepository,
            TimesheetJpaRepository timesheetJpaRepository,
            PayrollJpaRepository payrollJpaRepository,
            IdentityApi identityApi,
            ShippingApi shippingApi,
            SalaryCalculatorResolver salaryCalculatorResolver
    ) {
        this.hrRepository = hrRepository;
        this.timesheetJpaRepository = timesheetJpaRepository;
        this.payrollJpaRepository = payrollJpaRepository;
        this.identityApi = identityApi;
        this.shippingApi = shippingApi;
        this.salaryCalculatorResolver = salaryCalculatorResolver;
    }

    @Transactional(readOnly = true)
    public HrOverviewResponse overview(UserPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.roleCode());
        boolean isShipper = "SHIPPER".equals(principal.roleCode());

        List<PayrollItemResponse> payrolls = isShipper
                ? List.of()
                : (isAdmin ? hrRepository.listAllPayrolls() : hrRepository.listPayrollsForUser(principal.userId()));

        List<TimesheetItemResponse> timesheets = isShipper
                ? List.of()
                : (isAdmin
                ? hrRepository.listRecentTimesheets()
                : hrRepository.listRecentTimesheetsForUser(principal.userId()));

        List<ShipperTripItemResponse> shipperTrips = (isAdmin || isShipper)
                ? shippingApi.listShipperTrips(isAdmin ? null : principal.userId()).stream()
                        .map(t -> new ShipperTripItemResponse(
                                t.tripId(),
                                t.tripCode(),
                                t.tripDate(),
                                t.tripStatus(),
                                t.paymentAmount(),
                                t.paymentStatus(),
                                t.shipperName(),
                                t.stopCount()
                        ))
                        .toList()
                : List.of();

        List<StaffOptionResponse> staffOptions = isAdmin
                ? hrRepository.listStaffOptions()
                : List.of(new StaffOptionResponse(
                        principal.userId(),
                        principal.fullName(),
                        principal.roleName()
                ));

        return new HrOverviewResponse(payrolls, timesheets, shipperTrips, staffOptions);
    }

    @Transactional
    public HrActionResponse recordTimesheet(UserPrincipal principal, RecordTimesheetRequest request, String ip) {
        Long targetUserId = "ADMIN".equals(principal.roleCode()) && request.userId() != null
                ? request.userId()
                : principal.userId();
        boolean morning = Boolean.TRUE.equals(request.morning());
        boolean afternoon = Boolean.TRUE.equals(request.afternoon());
        BigDecimal hoursWorked = BigDecimal.valueOf((morning ? 4.0 : 0.0) + (afternoon ? 4.0 : 0.0));
        BigDecimal otHours = request.otHours() != null
                ? BigDecimal.valueOf(request.otHours())
                : BigDecimal.ZERO;
        String note = request.note() != null ? request.note().trim() : "";

        LocalDate today = LocalDate.now();
        Timesheet timesheet = timesheetJpaRepository.findByUserIdAndWorkDate(targetUserId, today)
                .map(existing -> {
                    existing.updateEntry(morning, afternoon, hoursWorked, otHours, request.farmId(), note, principal.userId());
                    return existing;
                })
                .orElseGet(() -> new Timesheet(
                        targetUserId,
                        today,
                        morning,
                        afternoon,
                        hoursWorked,
                        otHours,
                        request.farmId(),
                        note,
                        principal.userId()
                ));
        timesheetJpaRepository.save(timesheet);

        identityApi.audit(principal.userId(), "RECORD_TIMESHEET", "timesheets", targetUserId, ip);
        return new HrActionResponse("Đã lưu chấm công hôm nay thành công!");
    }

    @Transactional
    public HrActionResponse finalizePayroll(Long adminUserId, Long payrollId, String ip) {
        Payroll payroll = payrollJpaRepository.findById(payrollId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu lương."));
        payroll.finalizePayroll(adminUserId, LocalDateTime.now(ZoneOffset.UTC));
        payrollJpaRepository.save(payroll);

        identityApi.audit(adminUserId, "FINALIZE_PAYROLL", "payrolls", payrollId, ip);
        return new HrActionResponse("Đã chốt phiếu lương tháng thành công!");
    }

    public HrActionResponse payShipperTrip(Long adminUserId, Long tripId, String ip) {
        shippingApi.payShipperTrip(adminUserId, tripId, ip);
        return new HrActionResponse("Đã xác nhận thanh toán tiền chuyến cho tài xế!");
    }

    public long previewCalculatedAmount(String salaryType, SalaryInput input) {
        return salaryCalculatorResolver.resolve(salaryType).calculate(input);
    }
}
