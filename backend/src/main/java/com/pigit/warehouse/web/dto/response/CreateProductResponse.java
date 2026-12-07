package com.pigit.warehouse.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả tạo mặt hàng mới")
public record CreateProductResponse(
        @Schema(description = "ID mặt hàng vừa tạo", example = "10")
        Long productId,

        @Schema(description = "Thông báo kết quả", example = "Đã thêm mặt hàng CAM-01 thành công.")
        String message
) {
}
