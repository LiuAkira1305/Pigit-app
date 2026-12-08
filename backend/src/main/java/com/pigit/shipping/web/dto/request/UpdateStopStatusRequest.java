package com.pigit.shipping.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Yêu cầu cập nhật trạng thái điểm giao hàng")
public record UpdateStopStatusRequest(
        @NotBlank(message = "Trạng thái điểm giao là bắt buộc.")
        @Schema(description = "Trạng thái mới (DELIVERED, MISMATCH_QTY, FAILED)", example = "DELIVERED")
        String status,

        @Min(value = 0, message = "Số lượng thực giao không được âm.")
        @Schema(description = "Số bao thực giao (dùng khi MISMATCH_QTY)", example = "8")
        Integer deliveredQty,

        @Schema(description = "Ghi chú chênh lệch số lượng", example = "Thực giao 8/10 bao")
        String note,

        @Schema(description = "Lý do hẹn giao lại (dùng khi FAILED)", example = "Khách hẹn giao lại sau")
        String failReason
) {
}
