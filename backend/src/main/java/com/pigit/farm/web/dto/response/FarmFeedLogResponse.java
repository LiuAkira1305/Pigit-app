package com.pigit.farm.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Nhật ký cho ăn gần đây tại trang trại")
public record FarmFeedLogResponse(
        @JsonProperty("usage_id")
        @Schema(description = "ID nhật ký cho ăn", example = "10")
        Long usageId,

        @JsonProperty("usage_date")
        @Schema(description = "Ngày cho ăn")
        LocalDate usageDate,

        @JsonProperty("quantity")
        @Schema(description = "Số lượng cám", example = "4")
        Integer quantity,

        @JsonProperty("unit")
        @Schema(description = "Đơn vị tính", example = "bao")
        String unit,

        @JsonProperty("unit_cost")
        @Schema(description = "Đơn giá mỗi đơn vị (VNĐ)", example = "420000")
        Long unitCost,

        @JsonProperty("pen_name")
        @Schema(description = "Tên ô chuồng", example = "Chuồng A1")
        String penName,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trang trại", example = "Trại Hòa Vang")
        String farmName,

        @JsonProperty("feed_label")
        @Schema(description = "Tên loại cám", example = "Cám heo thịt CP-552")
        String feedLabel,

        @JsonProperty("recorded_by_name")
        @Schema(description = "Tên nhân viên ghi nhận", example = "Nguyễn Văn B")
        String recordedByName
) {
}
