package com.pigit.ledger.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu chỉnh sửa số tiền và chốt phiếu nháp vào Sổ chính")
public record AdjustDraftRequest(
        @NotNull(message = "Số tiền chốt sổ là bắt buộc.")
        @Min(value = 1, message = "Số tiền chốt sổ phải lớn hơn 0.")
        @Schema(description = "Số tiền mới sau điều chỉnh (VNĐ)", example = "2300000")
        Long newAmount,

        @Schema(description = "Ghi chú lý do chỉnh sửa", example = "Điều chỉnh lại chiết khấu theo số bao thực lấy")
        String note
) {
}
