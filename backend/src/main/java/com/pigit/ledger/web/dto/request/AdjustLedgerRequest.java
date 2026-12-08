package com.pigit.ledger.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu lập bút toán điều chỉnh trên Sổ chính")
public record AdjustLedgerRequest(
        @NotNull(message = "Mã bút toán sổ chính là bắt buộc.")
        @Schema(description = "ID bút toán gốc cần điều chỉnh", example = "12")
        Long ledgerId,

        @NotNull(message = "Số tiền điều chỉnh là bắt buộc.")
        @Schema(description = "Số tiền điều chỉnh có dấu (dương để tăng nợ, âm để giảm nợ)", example = "-500000")
        Long amount,

        @Schema(description = "Ghi chú lý do điều chỉnh", example = "Điều chỉnh giảm trừ chiết khấu")
        String note
) {
}
