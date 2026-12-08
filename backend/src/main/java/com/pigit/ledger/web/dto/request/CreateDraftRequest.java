package com.pigit.ledger.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu tạo phiếu nháp giao dịch công nợ")
public record CreateDraftRequest(
        @NotNull(message = "Mã khách hàng là bắt buộc.")
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @Schema(description = "Loại giao dịch (DEBT hoặc PAYMENT)", example = "DEBT")
        String transactionType,

        @NotNull(message = "Số tiền giao dịch là bắt buộc.")
        @Min(value = 1, message = "Số tiền giao dịch phải lớn hơn 0.")
        @Schema(description = "Số tiền giao dịch (VNĐ)", example = "2500000")
        Long amount,

        @Schema(description = "Ghi chú phiếu nháp", example = "Bán 10 bao cám tại quầy")
        String note
) {
}
