package com.pigit.warehouse.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Yêu cầu tạo mặt hàng cám mới")
public record CreateProductRequest(
        @NotBlank(message = "Mã cám và tên mặt hàng là bắt buộc.")
        @Schema(description = "Mã sản phẩm (tự động viết hoa)", example = "CAM-HEO-01")
        String code,

        @NotBlank(message = "Mã cám và tên mặt hàng là bắt buộc.")
        @Schema(description = "Tên mặt hàng", example = "Cám heo thịt giai đoạn 1")
        String name,

        @DecimalMin(value = "0.1", message = "Khối lượng bao phải lớn hơn 0.")
        @Schema(description = "Khối lượng mỗi bao (kg)", example = "25.0")
        Double weightKg,

        @Min(value = 0, message = "Giá nhập không được âm.")
        @Schema(description = "Giá nhập tham chiếu (VNĐ)", example = "400000")
        Long importPrice,

        @Min(value = 0, message = "Giá bán không được âm.")
        @Schema(description = "Giá bán niêm yết (VNĐ)", example = "465000")
        Long salePrice,

        @Min(value = 0, message = "Ngưỡng cảnh báo tồn kho không được âm.")
        @Schema(description = "Ngưỡng cảnh báo tồn kho tối thiểu tại kho nhà", example = "100")
        Integer minStockAlert
) {
}
