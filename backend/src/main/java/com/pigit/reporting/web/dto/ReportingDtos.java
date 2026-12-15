package com.pigit.reporting.web.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public final class ReportingDtos {

    private ReportingDtos() {
    }

    @Schema(description = "Số liệu tổng quan điều hành.")
    public record DashboardResponse(
            long totalDebt,
            long activeCustomers,
            long pendingOrders,
            long activeTrips,
            long lowStockCount,
            long raisingHerds,
            long openHealthAlerts,
            long draftPayrolls,
            List<JsonNode> debtAging,
            List<FarmProfitRow> farmProfit,
            List<JsonNode> lowStock,
            List<JsonNode> expiringLots
    ) {
    }

    public record FarmProfitRow(
            Long allocationId,
            String penName,
            String farmName,
            String batchCode,
            Integer initialQty,
            Integer currentQty,
            String status,
            Long revenue,
            Long seedCost,
            Long feedCost,
            Long medicineCost,
            Double laborCost,
            Long profit
    ) {
    }

    public record CustomerPurchaseRow(
            Long customerId,
            String fullName,
            String phone,
            Long productId,
            String productCode,
            String productName,
            Integer totalQty,
            Double totalWeightKg
    ) {
    }

    public record ActiveFarmRow(Long farmId, String farmName, String address) {
    }

    public record HrReportOverviewResponse(
            List<JsonNode> payrolls,
            List<JsonNode> timesheets,
            List<JsonNode> shipperTrips,
            List<JsonNode> salaryConfigs
    ) {
    }

    public record LogisticsReportOverviewResponse(
            List<JsonNode> pendingOrders,
            List<JsonNode> trips,
            List<JsonNode> shippers
    ) {
    }
}
