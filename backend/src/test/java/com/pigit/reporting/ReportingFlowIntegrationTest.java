package com.pigit.reporting;

import com.pigit.reporting.application.ReportingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class ReportingFlowIntegrationTest {

    @Autowired
    private ReportingService reportingService;

    @Autowired
    private ReportingApi reportingApi;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void dashboardAndDebtAgingAndPurchasesAreReadable() {
        var dashboard = reportingService.dashboard();
        assertTrue(dashboard.totalDebt() >= 0);
        assertNotNull(dashboard.debtAging());
        assertNotNull(dashboard.farmProfit());

        Map<String, Object> dashboardMap = reportingApi.dashboard();
        assertTrue(dashboardMap.containsKey("totalDebt"));
        assertTrue(dashboardMap.containsKey("debtAging"));
        assertTrue(dashboardMap.containsKey("farmProfit"));

        List<Map<String, Object>> aging = reportingApi.debtAging();
        assertFalse(aging.isEmpty());

        List<Map<String, Object>> purchases = reportingApi.customerPurchases();
        assertNotNull(purchases);

        Map<String, Object> logistics = reportingApi.logisticsOverview();
        assertTrue(logistics.containsKey("pendingOrders"));
        assertTrue(logistics.containsKey("trips"));

        Map<String, Object> hr = reportingApi.hrOverview();
        assertTrue(hr.containsKey("payrolls"));
        assertTrue(hr.containsKey("timesheets"));
    }

    @Test
    void farmProfit_laborCostIsSplitProportionally_notDuplicatedPerPen() {
        // Find a farm that has finalized payroll labor cost and multiple raising/closed allocations
        List<Map<String, Object>> profits = reportingApi.farmProfit();
        assertFalse(profits.isEmpty(), "Expected farm profit rows from seed data");

        // Group labor by farm_name for a given month-overlap scenario:
        // Sum of allocation labor_cost at a farm must equal sum of v_farm_labor_cost for months
        // that overlap ANY allocation at that farm (approx check: no per-pen duplication of full farm total).
        Map<String, Double> laborByFarm = new java.util.HashMap<>();
        Map<String, Integer> allocCountByFarm = new java.util.HashMap<>();
        for (Map<String, Object> row : profits) {
            String farm = String.valueOf(row.get("farm_name"));
            double labor = ((Number) row.get("labor_cost")).doubleValue();
            laborByFarm.merge(farm, labor, Double::sum);
            allocCountByFarm.merge(farm, 1, Integer::sum);
            assertTrue(row.containsKey("profit"));
            assertTrue(row.containsKey("revenue"));
            assertTrue(row.containsKey("seed_cost"));
        }

        for (Map.Entry<String, Double> e : laborByFarm.entrySet()) {
            String farm = e.getKey();
            int allocCount = allocCountByFarm.get(farm);
            if (allocCount < 2) {
                continue;
            }
            Long farmId = jdbc.queryForObject(
                    "SELECT farm_id FROM farms WHERE farm_name = ? LIMIT 1", Long.class, farm
            );
            Double fullFarmLaborAllMonths = jdbc.queryForObject(
                    "SELECT COALESCE(SUM(labor_cost), 0) FROM v_farm_labor_cost WHERE farm_id = ?",
                    Double.class, farmId
            );
            // Old buggy formula assigned SUM(all months) to EACH allocation → total = full * allocCount.
            // Fixed formula: allocated labor across herds <= full farm labor (with floating rounding).
            assertTrue(
                    e.getValue() <= fullFarmLaborAllMonths + 1.0,
                    "Farm " + farm + " labor across allocations (" + e.getValue()
                            + ") must not exceed farm labor total (" + fullFarmLaborAllMonths
                            + ") — duplicated per pen?"
            );
            assertTrue(
                    e.getValue() < fullFarmLaborAllMonths * allocCount - 1.0
                            || fullFarmLaborAllMonths == 0,
                    "Labor must not be duplicated for every allocation at farm " + farm
            );
        }
    }

    @Test
    void portalReadModelHidesSensitiveInternalIds() {
        Long customerId = jdbc.queryForObject(
                "SELECT customer_id FROM customers WHERE is_active = TRUE ORDER BY customer_id LIMIT 1",
                Long.class
        );
        Map<String, Object> portal = reportingApi.portalForCustomer(customerId);
        assertNotNull(portal.get("profile"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> orders = (List<Map<String, Object>>) portal.get("orders");
        for (Map<String, Object> order : orders) {
            assertTrue(String.valueOf(order.get("orderCode")).startsWith("ORD-"));
            assertFalse(order.containsKey("order_id"));
            assertFalse(order.containsKey("created_by"));
            assertFalse(order.containsKey("source_type"));
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> debt = (List<Map<String, Object>>) portal.get("debtHistory");
        for (Map<String, Object> d : debt) {
            assertTrue(String.valueOf(d.get("entryCode")).startsWith("SC-"));
            assertFalse(d.containsKey("source_type"));
            assertFalse(d.containsKey("created_by"));
            assertFalse(d.containsKey("draft_id"));
        }
    }
}
