package com.pigit.ledger.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả ghi bút toán vào Sổ chính")
public record LedgerActionResponse(
        @Schema(description = "ID bút toán Sổ chính vừa tạo", example = "101")
        Long ledgerId,

        @Schema(description = "Thông báo kết quả", example = "Đã duyệt phiếu #DN-15 vào Sổ chính (#SC-101).")
        String message
) {
}
