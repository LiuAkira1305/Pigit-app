package com.pigit.ledger.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả tạo phiếu nháp mới")
public record CreateDraftResponse(
        @Schema(description = "ID phiếu nháp vừa tạo", example = "15")
        Long draftId,

        @Schema(description = "Thông báo kết quả", example = "Đã lưu phiếu nháp #DN-15 chờ duyệt!")
        String message
) {
}
