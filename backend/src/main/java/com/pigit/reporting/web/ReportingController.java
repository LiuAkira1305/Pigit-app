package com.pigit.reporting.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.pigit.identity.UserPrincipal;
import com.pigit.reporting.application.ReportingService;
import com.pigit.reporting.web.dto.ReportingDtos.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pigit.shared.web.jdbc.JdbcRows;

import java.util.List;

@Tag(name = "Reports", description = "Báo cáo tổng hợp (CQRS read-only).")
@RestController
@RequestMapping("/api/reports")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public DashboardResponse dashboard() {
        return reportingService.dashboard();
    }

    @GetMapping("/debt-aging")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public List<JsonNode> debtAging() {
        return reportingService.debtAging();
    }

    @GetMapping("/farm-profit")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public List<FarmProfitRow> farmProfit() {
        return reportingService.farmProfit();
    }

    @GetMapping("/customer-purchases")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<CustomerPurchaseRow> customerPurchases() {
        return reportingService.customerPurchases();
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<JsonNode> customersWithBalances() {
        return JdbcRows.asJsonNodes(reportingService.customersWithBalances());
    }

    @GetMapping("/hr")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public HrReportOverviewResponse hrOverview() {
        return reportingService.hrOverview();
    }

    @GetMapping("/logistics")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','SHIPPER')")
    public LogisticsReportOverviewResponse logisticsOverview(@AuthenticationPrincipal UserPrincipal principal) {
        if ("SHIPPER".equals(principal.roleCode())) {
            return reportingService.logisticsOverviewForShipper(principal.userId());
        }
        return reportingService.logisticsOverview();
    }

    @GetMapping("/farms")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    public List<ActiveFarmRow> activeFarms() {
        return reportingService.activeFarms();
    }
}
