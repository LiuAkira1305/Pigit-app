package com.pigit.warehouse.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin trại đang hoạt động cho bộ lọc và điều chuyển kho")
public record FarmOptionResponse(
        @JsonProperty("farm_id")
        @Schema(description = "ID trại", example = "1")
        Long farmId,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trại", example = "Trại Hòa Vang")
        String farmName
) {
}
