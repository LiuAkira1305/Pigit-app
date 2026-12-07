package com.pigit.warehouse.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả lập phiếu nhập kho")
public record StockIntakeResponse(
        @Schema(description = "ID phiếu nhập kho vừa tạo", example = "5")
        Long batchId,

        @Schema(description = "Tổng số bao đã nhập", example = "150")
        Integer totalBags,

        @Schema(description = "Thông báo kết quả", example = "Đã nhập thành công +150 bao vào kho!")
        String message
) {
}
