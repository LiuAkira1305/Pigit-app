package com.pigit.shipping.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Yêu cầu xếp chuyến giao hàng cho tài xế")
public record CreateTripRequest(
        @NotNull(message = "Vui lòng chọn tài xế giao hàng.")
        @Schema(description = "ID tài xế (role SHIPPER)", example = "4")
        Long shipperId,

        @Min(value = 0, message = "Tiền công chuyến không được âm.")
        @Schema(description = "Tiền công trả tài xế (VNĐ)", example = "450000")
        Long paymentAmount,

        @NotEmpty(message = "Cần chọn ít nhất 1 đơn hàng để xếp chuyến.")
        @Schema(description = "Danh sách ID đơn hàng theo thứ tự điểm dừng", example = "[101, 102]")
        List<@NotNull(message = "ID đơn hàng không được để trống.") Long> orderIds
) {
}
