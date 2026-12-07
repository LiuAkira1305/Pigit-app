package com.pigit.customer.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu cập nhật hạn mức công nợ")
public record UpdateCreditLimitRequest(
        @NotNull(message = "Hạn mức công nợ là bắt buộc.")
        @Min(value = 0, message = "Hạn mức công nợ không được âm.")
        @Schema(description = "Hạn mức công nợ mới (VNĐ)", example = "80000000")
        Long creditLimit
) {
}
