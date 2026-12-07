package com.pigit.customer.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả cập nhật hạn mức công nợ")
public record UpdateCreditLimitResponse(
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @Schema(description = "Hạn mức công nợ mới (VNĐ)", example = "80000000")
        Long creditLimit,

        @Schema(description = "Thông báo kết quả", example = "Đã cập nhật hạn mức nợ thành công.")
        String message
) {
}
