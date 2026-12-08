package com.pigit.ledger.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu ghi nhận thu nợ trực tiếp từ khách hàng")
public record RecordPaymentRequest(
        @NotNull(message = "Mã khách hàng là bắt buộc.")
        @Schema(description = "ID khách hàng trả nợ", example = "1")
        Long customerId,

        @NotNull(message = "Số tiền thanh toán là bắt buộc.")
        @Min(value = 1, message = "Số tiền thanh toán phải lớn hơn 0.")
        @Schema(description = "Số tiền thanh toán (VNĐ)", example = "5000000")
        Long amount,

        @Schema(description = "Ghi chú thanh toán", example = "Khách trả nợ tại cửa hàng")
        String note
) {
}
