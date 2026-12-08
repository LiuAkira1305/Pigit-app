package com.pigit.shipping.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Yêu cầu tạo đơn hàng giao xe tải từ POS")
public record CreateDeliveryOrderRequest(
        @NotNull(message = "Mã khách hàng là bắt buộc.")
        @Schema(description = "ID khách hàng", example = "1")
        Long customerId,

        @Schema(description = "Ghi chú đơn hàng", example = "Giao sáng sớm tại trại")
        String note,

        @NotEmpty(message = "Đơn hàng phải có ít nhất 1 mặt hàng.")
        @Valid
        @Schema(description = "Danh sách mặt hàng")
        List<DeliveryOrderItemRequest> items
) {
}
