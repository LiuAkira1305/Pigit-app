package com.pigit.reporting;

public record FarmProfitReport(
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
        Long laborCost
) {
}
