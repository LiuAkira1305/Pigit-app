package com.pigit.farm.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu chốt xuất chuồng bán heo")
public record HarvestRequest(
        @NotNull(message = "Mã đàn phân bổ là bắt buộc.")
        @Schema(description = "ID phân bổ đàn heo", example = "1")
        Long allocationId,

        @NotNull(message = "Số con xuất bán là bắt buộc.")
        @Min(value = 1, message = "Số con xuất bán phải lớn hơn 0.")
        @Schema(description = "Số lượng heo xuất bán", example = "10")
        Integer soldQty,

        @NotNull(message = "Tổng trọng lượng là bắt buộc.")
        @DecimalMin(value = "0.0", inclusive = false, message = "Tổng trọng lượng phải lớn hơn 0.")
        @Schema(description = "Tổng khối lượng cân (kg)", example = "1050.0")
        Double totalWeightKg,

        @NotNull(message = "Đơn giá mỗi kg là bắt buộc.")
        @Min(value = 0, message = "Đơn giá không được âm.")
        @Schema(description = "Giá bán mỗi kg (VNĐ)", example = "68000")
        Long pricePerKg,

        @Schema(description = "Tên thương lái / người mua", example = "Thương lái Hoàng Phúc · Đà Nẵng")
        String buyer
) {
}
