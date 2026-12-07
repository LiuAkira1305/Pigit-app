package com.pigit.farm.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Thông tin ô chuồng kèm đàn heo đang nuôi")
public record FarmPenResponse(
        @JsonProperty("pen_id")
        @Schema(description = "ID ô chuồng", example = "1")
        Long penId,

        @JsonProperty("farm_id")
        @Schema(description = "ID trang trại", example = "1")
        Long farmId,

        @JsonProperty("pen_name")
        @Schema(description = "Tên ô chuồng", example = "Chuồng A1")
        String penName,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trang trại", example = "Trại Hòa Vang")
        String farmName,

        @JsonProperty("allocation_id")
        @Schema(description = "ID phân bổ đàn hiện tại (null nếu chuồng trống)", example = "1")
        Long allocationId,

        @JsonProperty("initial_qty")
        @Schema(description = "Số lượng ban đầu của đàn", example = "50")
        Integer initialQty,

        @JsonProperty("current_qty")
        @Schema(description = "Số lượng heo hiện tại trong chuồng", example = "48")
        Integer currentQty,

        @JsonProperty("allocated_date")
        @Schema(description = "Ngày đưa đàn vào chuồng")
        LocalDate allocatedDate,

        @JsonProperty("status")
        @Schema(description = "Trạng thái phân bổ (RAISING)", example = "RAISING")
        String status,

        @JsonProperty("batch_code")
        @Schema(description = "Mã lô nhập giống", example = "LOH-20261106-A")
        String batchCode,

        @JsonProperty("source")
        @Schema(description = "Nguồn heo giống", example = "Trại giống CP")
        String source,

        @JsonProperty("expected_export_date")
        @Schema(description = "Ngày dự kiến xuất chuồng")
        LocalDate expectedExportDate,

        @JsonProperty("active_alerts")
        @Schema(description = "Số cảnh báo sức khỏe chưa xử lý", example = "1")
        Long activeAlerts
) {
}
