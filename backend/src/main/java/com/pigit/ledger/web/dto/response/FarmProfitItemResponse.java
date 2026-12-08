package com.pigit.ledger.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết lãi lỗ theo từng chuồng nuôi")
public record FarmProfitItemResponse(
        @JsonProperty("allocation_id")
        @Schema(description = "ID đợt phân bổ heo vào chuồng", example = "1")
        Long allocationId,

        @JsonProperty("pen_name")
        @Schema(description = "Tên chuồng nuôi", example = "Chuồng A1")
        String penName,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trang trại", example = "Trại Hòa Vang")
        String farmName,

        @JsonProperty("batch_code")
        @Schema(description = "Mã lô heo giống", example = "LOT-2026-01")
        String batchCode,

        @JsonProperty("initial_qty")
        @Schema(description = "Số lượng heo ban đầu", example = "50")
        Integer initialQty,

        @JsonProperty("current_qty")
        @Schema(description = "Số lượng heo hiện tại", example = "48")
        Integer currentQty,

        @JsonProperty("status")
        @Schema(description = "Trạng thái lứa nuôi", example = "ACTIVE")
        String status,

        @JsonProperty("revenue")
        @Schema(description = "Doanh thu bán heo (VNĐ)", example = "250000000")
        Long revenue,

        @JsonProperty("seed_cost")
        @Schema(description = "Chi phí con giống (VNĐ)", example = "75000000")
        Long seedCost,

        @JsonProperty("feed_cost")
        @Schema(description = "Chi phí thức ăn (VNĐ)", example = "100000000")
        Long feedCost,

        @JsonProperty("medicine_cost")
        @Schema(description = "Chi phí thuốc thú y (VNĐ)", example = "5000000")
        Long medicineCost,

        @JsonProperty("labor_cost")
        @Schema(description = "Chi phí nhân công phân bổ theo trại (VNĐ)", example = "12000000")
        Long laborCost
) {
}
