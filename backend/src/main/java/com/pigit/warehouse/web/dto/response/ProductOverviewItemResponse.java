package com.pigit.warehouse.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Thông tin tổng quan mặt hàng cám và tồn kho")
public record ProductOverviewItemResponse(
        @JsonProperty("product_id")
        @Schema(description = "ID sản phẩm", example = "1")
        Long productId,

        @JsonProperty("product_code")
        @Schema(description = "Mã sản phẩm", example = "CAM-01")
        String productCode,

        @JsonProperty("product_name")
        @Schema(description = "Tên sản phẩm", example = "Cám heo con tập ăn")
        String productName,

        @JsonProperty("unit")
        @Schema(description = "Đơn vị tính", example = "bao")
        String unit,

        @JsonProperty("unit_weight_kg")
        @Schema(description = "Khối lượng mỗi đơn vị (kg)", example = "25.00")
        BigDecimal unitWeightKg,

        @JsonProperty("import_price")
        @Schema(description = "Giá nhập tham chiếu (VNĐ)", example = "400000")
        Long importPrice,

        @JsonProperty("sale_price")
        @Schema(description = "Giá bán hiện tại (VNĐ)", example = "465000")
        Long salePrice,

        @JsonProperty("min_stock_alert")
        @Schema(description = "Ngưỡng cảnh báo tồn kho tại kho nhà", example = "50")
        Integer minStockAlert,

        @JsonProperty("category_name")
        @Schema(description = "Tên danh mục", example = "Cám heo")
        String categoryName,

        @JsonProperty("supplier_name")
        @Schema(description = "Tên nhà cung cấp", example = "CP Việt Nam")
        String supplierName,

        @JsonProperty("home_stock")
        @Schema(description = "Tồn kho tại cửa hàng (bao)", example = "120")
        Long homeStock,

        @JsonProperty("farm_stock")
        @Schema(description = "Tổng tồn kho tại các trại (bao)", example = "80")
        Long farmStock
) {
}
