package com.pigit.shipping.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả tạo đơn giao xe tải")
public record CreateDeliveryOrderResponse(
        @Schema(description = "ID đơn hàng vừa tạo", example = "101")
        Long orderId,

        @Schema(description = "Thông báo kết quả")
        String message
) {
}
