package com.pigit.farm.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Chi tiết đàn heo phân bổ theo chuồng và chỉ số tài chính P&L")
public record FarmAllocationResponse(
        @JsonProperty("allocation_id")
        @Schema(description = "ID phân bổ đàn", example = "1")
        Long allocationId,

        @JsonProperty("import_batch_id")
        @Schema(description = "ID lô nhập giống", example = "1")
        Long importBatchId,

        @JsonProperty("pen_id")
        @Schema(description = "ID ô chuồng", example = "1")
        Long penId,

        @JsonProperty("allocated_date")
        @Schema(description = "Ngày phân bổ vào chuồng")
        LocalDate allocatedDate,

        @JsonProperty("initial_qty")
        @Schema(description = "Số lượng ban đầu", example = "50")
        Integer initialQty,

        @JsonProperty("current_qty")
        @Schema(description = "Số lượng hiện còn", example = "48")
        Integer currentQty,

        @JsonProperty("status")
        @Schema(description = "Trạng thái đàn (RAISING / CLOSED)", example = "RAISING")
        String status,

        @JsonProperty("pen_name")
        @Schema(description = "Tên ô chuồng", example = "Chuồng A1")
        String penName,

        @JsonProperty("farm_id")
        @Schema(description = "ID trang trại", example = "1")
        Long farmId,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trang trại", example = "Trại Hòa Vang")
        String farmName,

        @JsonProperty("batch_code")
        @Schema(description = "Mã lô nhập giống", example = "LOH-20261106-A")
        String batchCode,

        @JsonProperty("import_date")
        @Schema(description = "Ngày nhập lô giống")
        LocalDate importDate,

        @JsonProperty("expected_export_date")
        @Schema(description = "Ngày dự kiến xuất chuồng")
        LocalDate expectedExportDate,

        @JsonProperty("source")
        @Schema(description = "Nguồn heo giống", example = "Trại giống CP")
        String source,

        @JsonProperty("days_raised")
        @Schema(description = "Số ngày đã nuôi", example = "45")
        Integer daysRaised,

        @JsonProperty("dead_qty")
        @Schema(description = "Tổng số con hao hụt", example = "2")
        Integer deadQty,

        @JsonProperty("sold_qty")
        @Schema(description = "Tổng số con đã xuất bán", example = "0")
        Integer soldQty,

        @JsonProperty("revenue")
        @Schema(description = "Doanh thu bán heo (VNĐ)", example = "0")
        BigDecimal revenue,

        @JsonProperty("seed_cost")
        @Schema(description = "Chi phí con giống (VNĐ)", example = "75000000")
        BigDecimal seedCost,

        @JsonProperty("feed_cost")
        @Schema(description = "Chi phí cám đã dùng (VNĐ)", example = "32000000")
        BigDecimal feedCost,

        @JsonProperty("medicine_cost")
        @Schema(description = "Chi phí thuốc thú y (VNĐ)", example = "1500000")
        BigDecimal medicineCost,

        @JsonProperty("total_feed_bags")
        @Schema(description = "Tổng số bao cám đã cho ăn", example = "80")
        BigDecimal totalFeedBags
) {
}
