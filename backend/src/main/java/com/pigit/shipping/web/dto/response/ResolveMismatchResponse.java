package com.pigit.shipping.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả chốt đơn giao lệch vào Sổ chính")
public record ResolveMismatchResponse(
        @Schema(description = "ID bút toán Sổ chính vừa ghi", example = "88")
        Long ledgerId,

        @Schema(description = "Thông báo kết quả")
        String message
) {
}
