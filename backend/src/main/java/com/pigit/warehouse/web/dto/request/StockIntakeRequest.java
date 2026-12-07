package com.pigit.warehouse.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Yêu cầu lập phiếu nhập kho từ nhà máy")
public record StockIntakeRequest(
        @Schema(description = "ID nhà cung cấp (mặc định lấy nhà cung cấp đầu tiên nếu để trống)", example = "1")
        Long supplierId,

        @Schema(description = "Ngày nhập kho (YYYY-MM-DD)", example = "2026-12-08")
        LocalDate importDate,

        @Schema(description = "Ghi chú phiếu nhập", example = "Nhập bổ sung cám từ nhà máy")
        String note,

        @NotEmpty(message = "Phiếu nhập phải có ít nhất 1 dòng hàng.")
        @Valid
        @Schema(description = "Danh sách các dòng hàng nhập kho")
        List<StockIntakeLineRequest> lines
) {
}
