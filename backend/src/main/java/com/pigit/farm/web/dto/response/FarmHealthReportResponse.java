package com.pigit.farm.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Thông tin báo cáo sức khỏe đàn heo")
public record FarmHealthReportResponse(
        @JsonProperty("health_id")
        @Schema(description = "ID báo cáo sức khỏe", example = "1")
        Long healthId,

        @JsonProperty("allocation_id")
        @Schema(description = "ID phân bổ đàn heo", example = "1")
        Long allocationId,

        @JsonProperty("report_date")
        @Schema(description = "Ngày báo cáo")
        LocalDate reportDate,

        @JsonProperty("sick_qty")
        @Schema(description = "Số lượng heo bệnh", example = "2")
        Integer sickQty,

        @JsonProperty("symptoms")
        @Schema(description = "Triệu chứng ghi nhận", example = "Heo ăn ít buổi sáng")
        String symptoms,

        @JsonProperty("status")
        @Schema(description = "Trạng thái xử lý (NEEDS_RESOLUTION / RESOLVED)", example = "NEEDS_RESOLUTION")
        String status,

        @JsonProperty("treatment_note")
        @Schema(description = "Phác đồ điều trị")
        String treatmentNote,

        @JsonProperty("treatment_cost")
        @Schema(description = "Chi phí điều trị (VNĐ)", example = "1500000")
        Long treatmentCost,

        @JsonProperty("resolved_at")
        @Schema(description = "Thời điểm xử lý (UTC)")
        LocalDateTime resolvedAt,

        @JsonProperty("pen_name")
        @Schema(description = "Tên ô chuồng", example = "Chuồng A1")
        String penName,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trang trại", example = "Trại Hòa Vang")
        String farmName,

        @JsonProperty("reported_by_name")
        @Schema(description = "Tên người báo cáo", example = "Nguyễn Văn B")
        String reportedByName,

        @JsonProperty("resolved_by_name")
        @Schema(description = "Tên người xử lý")
        String resolvedByName
) {
}
