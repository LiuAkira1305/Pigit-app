package com.pigit.farm.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin trang trại đang hoạt động")
public record FarmItemResponse(
        @JsonProperty("farm_id")
        @Schema(description = "ID trang trại", example = "1")
        Long farmId,

        @JsonProperty("farm_name")
        @Schema(description = "Tên trang trại", example = "Trại Hòa Vang")
        String farmName,

        @JsonProperty("address")
        @Schema(description = "Địa chỉ trang trại", example = "Hòa Phong, Hòa Vang, Đà Nẵng")
        String address
) {
}
