package com.pigit.shipping.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin tài xế đang hoạt động")
public record ShipperOptionResponse(
        @JsonProperty("user_id")
        @Schema(description = "ID tài xế", example = "4")
        Long userId,

        @JsonProperty("full_name")
        @Schema(description = "Họ tên tài xế", example = "Lê Văn C")
        String fullName,

        @Schema(description = "Số điện thoại tài xế", example = "0905999888")
        String phone
) {
}
