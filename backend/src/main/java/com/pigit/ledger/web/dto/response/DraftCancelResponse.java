package com.pigit.ledger.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả hủy phiếu nháp")
public record DraftCancelResponse(
        @Schema(description = "Thông báo kết quả", example = "Đã hủy phiếu nháp #DN-15.")
        String message
) {
}
