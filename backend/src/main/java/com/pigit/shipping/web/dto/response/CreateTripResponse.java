package com.pigit.shipping.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả xếp chuyến giao hàng")
public record CreateTripResponse(
        @Schema(description = "ID chuyến xe vừa tạo", example = "5")
        Long tripId,

        @Schema(description = "Mã chuyến xe", example = "CH-1234")
        String tripCode,

        @Schema(description = "Thông báo kết quả")
        String message
) {
}
