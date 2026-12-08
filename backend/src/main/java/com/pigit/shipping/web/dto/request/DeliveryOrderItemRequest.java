package com.pigit.shipping.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Chi tiết mặt hàng trong đơn giao xe tải")
public record DeliveryOrderItemRequest(
        @NotNull(message = "Mã sản phẩm là bắt buộc.")
        @Schema(description = "ID sản phẩm", example = "1")
        Long productId,

        @NotNull(message = "Số lượng đặt là bắt buộc.")
        @Min(value = 1, message = "Số lượng đặt phải lớn hơn 0.")
        @Schema(description = "Số lượng bao đặt", example = "10")
        Integer qty,

        @NotNull(message = "Đơn giá là bắt buộc.")
        @Min(value = 0, message = "Đơn giá không được âm.")
        @Schema(description = "Đơn giá (VNĐ/bao)", example = "285000")
        Long unitPrice
) {
}
