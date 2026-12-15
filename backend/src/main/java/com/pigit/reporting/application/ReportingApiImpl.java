package com.pigit.reporting.application;

import com.pigit.reporting.ReportingApi;
import com.pigit.reporting.web.dto.ReportingDtos.*;
import com.pigit.shared.web.jdbc.JdbcRows;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportingApiImpl implements ReportingApi {

    private final ReportingService reportingService;

    public ReportingApiImpl(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @Override
    public List<Map<String, Object>> debtAging() {
        return JdbcRows.jsonNodesToMaps(reportingService.debtAging());
    }

    @Override
    public List<Map<String, Object>> farmProfit() {
        return reportingService.farmProfit().stream().map(JdbcRows::toLinkedMap).toList();
    }

    @Override
    public Map<String, Object> dashboard() {
        DashboardResponse d = reportingService.dashboard();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalDebt", d.totalDebt());
        result.put("activeCustomers", d.activeCustomers());
        result.put("pendingOrders", d.pendingOrders());
        result.put("activeTrips", d.activeTrips());
        result.put("lowStockCount", d.lowStockCount());
        result.put("raisingHerds", d.raisingHerds());
        result.put("openHealthAlerts", d.openHealthAlerts());
        result.put("draftPayrolls", d.draftPayrolls());
        result.put("debtAging", JdbcRows.jsonNodesToMaps(d.debtAging()));
        result.put("farmProfit", d.farmProfit().stream().map(JdbcRows::toLinkedMap).toList());
        result.put("lowStock", JdbcRows.jsonNodesToMaps(d.lowStock()));
        result.put("expiringLots", JdbcRows.jsonNodesToMaps(d.expiringLots()));
        return result;
    }

    @Override
    public List<Map<String, Object>> customerPurchases() {
        return reportingService.customerPurchases().stream().map(JdbcRows::toLinkedMap).toList();
    }

    @Override
    public List<Map<String, Object>> customersWithBalances() {
        return reportingService.customersWithBalances();
    }

    @Override
    public Map<String, Object> portalForCustomer(Long customerId) {
        return reportingService.portalForCustomer(customerId);
    }

    @Override
    public Map<String, Object> hrOverview() {
        HrReportOverviewResponse h = reportingService.hrOverview();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("payrolls", JdbcRows.jsonNodesToMaps(h.payrolls()));
        result.put("timesheets", JdbcRows.jsonNodesToMaps(h.timesheets()));
        result.put("shipperTrips", JdbcRows.jsonNodesToMaps(h.shipperTrips()));
        result.put("salaryConfigs", JdbcRows.jsonNodesToMaps(h.salaryConfigs()));
        return result;
    }

    @Override
    public Map<String, Object> logisticsOverview() {
        return logisticsToMap(reportingService.logisticsOverview());
    }

    @Override
    public Map<String, Object> logisticsOverviewForShipper(Long shipperId) {
        return logisticsToMap(reportingService.logisticsOverviewForShipper(shipperId));
    }

    @Override
    public List<Map<String, Object>> activeFarms() {
        return reportingService.activeFarms().stream().map(JdbcRows::toLinkedMap).toList();
    }

    private static Map<String, Object> logisticsToMap(LogisticsReportOverviewResponse logistics) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendingOrders", JdbcRows.jsonNodesToMaps(logistics.pendingOrders()));
        result.put("trips", JdbcRows.jsonNodesToMaps(logistics.trips()));
        result.put("shippers", JdbcRows.jsonNodesToMaps(logistics.shippers()));
        return result;
    }
}