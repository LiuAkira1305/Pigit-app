package com.pigit.warehouse.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu chuyển cám từ kho cửa hàng sang kho trại")
public record StockTransferRequest(
        @NotNull(message = "Sản phẩm là bắt buộc.")
        @Schema(description = "ID sản phẩm cần chuyển", example = "1")
        Long productId,

        @NotNull(message = "Trại nhận là bắt buộc.")
        @Schema(description = "ID trại nhận cám", example = "1")
        Long farmId,

        @NotNull(message = "Số lượng chuyển là bắt buộc.")
        @Min(value = 1, message = "Số bao chuyển phải lớn hơn 0.")
        @Schema(description = "Số lượng bao cần chuyển", example = "20")
        Integer qty
) {
}
