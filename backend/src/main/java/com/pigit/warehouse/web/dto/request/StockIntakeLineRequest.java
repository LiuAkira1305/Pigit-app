package com.pigit.warehouse.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Schema(description = "Chi tiết một dòng hàng trong phiếu nhập kho")
public record StockIntakeLineRequest(
        @NotNull(message = "Sản phẩm là bắt buộc.")
        @Schema(description = "ID sản phẩm", example = "1")
        Long productId,

        @NotNull(message = "Số lượng nhập là bắt buộc.")
        @Min(value = 1, message = "Số lượng nhập phải lớn hơn 0.")
        @Schema(description = "Số lượng bao nhập", example = "50")
        Integer qty,

        @NotNull(message = "Đơn giá nhập là bắt buộc.")
        @Min(value = 0, message = "Đơn giá nhập không được âm.")
        @Schema(description = "Đơn giá nhập thực tế (VNĐ/bao)", example = "400000")
        Long unitCost,

        @Schema(description = "ID trại nhận hàng (null nếu nhập về kho cửa hàng)", example = "1")
        Long farmId,

        @Schema(description = "Ngày sản xuất (YYYY-MM-DD)", example = "2026-12-01")
        LocalDate mfgDate
) {
}
