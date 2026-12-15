package com.pigit.hr.web;

import com.pigit.hr.application.HrService;
import com.pigit.hr.web.dto.HrDtos.*;
import com.pigit.identity.UserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "HR", description = "Lương, chấm công và thanh toán shipper.")
@RestController
@RequestMapping("/api/hr")
public class HrController {

    private final HrService hrService;

    public HrController(HrService hrService) {
        this.hrService = hrService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF','SHIPPER')")
    public HrOverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return hrService.overview(principal);
    }

    @GetMapping("/salary-configs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<JsonNode> listSalaryConfigs() {
        return hrService.listSalaryConfigs();
    }

    @PostMapping("/salary-configs")
    @PreAuthorize("hasRole('ADMIN')")
    public SalaryConfigCreateResponse createSalaryConfig(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody SalaryConfigRequest body,
            HttpServletRequest request
    ) {
        return hrService.createSalaryConfig(admin.userId(), body, request.getRemoteAddr());
    }

    @DeleteMapping("/salary-configs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ConfigIdMessageResponse deleteSalaryConfig(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return hrService.deleteSalaryConfig(admin.userId(), id, request.getRemoteAddr());
    }

    @PostMapping("/timesheets")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public TimesheetRecordedResponse recordTimesheet(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TimesheetRequest body,
            HttpServletRequest request
    ) {
        return hrService.recordTimesheet(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/payrolls/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public GeneratePayrollsResponse generatePayrolls(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody GeneratePayrollRequest body,
            HttpServletRequest request
    ) {
        return hrService.generatePayrolls(admin.userId(), body, request.getRemoteAddr());
    }

    @PatchMapping("/payrolls/{id}/adjustment")
    @PreAuthorize("hasRole('ADMIN')")
    public PayrollAdjustResponse adjustPayroll(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody AdjustPayrollRequest body,
            HttpServletRequest request
    ) {
        return hrService.adjustPayroll(admin.userId(), id, body, request.getRemoteAddr());
    }

    @PostMapping("/payrolls/{id}/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public PayrollIdMessageResponse finalizePayroll(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return hrService.finalizePayroll(admin.userId(), id, request.getRemoteAddr());
    }

    @PostMapping("/trips/{tripId}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    public PayShipperTripResponse payShipperTrip(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long tripId,
            @Valid @RequestBody(required = false) PayShipperTripRequest body,
            HttpServletRequest request
    ) {
        Long paymentAmount = body != null ? body.paymentAmount() : null;
        return hrService.payShipperTrip(admin.userId(), tripId, paymentAmount, request.getRemoteAddr());
    }
}