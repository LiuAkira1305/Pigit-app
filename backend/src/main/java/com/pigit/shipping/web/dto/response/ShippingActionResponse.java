package com.pigit.shipping.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Phản hồi thao tác giao vận")
public record ShippingActionResponse(
        @Schema(description = "Thông báo kết quả")
        String message
) {
}
