package com.pigit.warehouse.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Thông tin chi tiết lô hàng tồn kho và hạn sử dụng")
public record LotOverviewItemResponse(
        @JsonProperty("detail_id")
        @Schema(description = "ID chi tiết lô nhập", example = "1")
        Long detailId,

        @JsonProperty("batch_id")
        @Schema(description = "ID phiếu nhập kho", example = "1")
        Long batchId,

        @JsonProperty("product_id")
        @Schema(description = "ID sản phẩm", example = "1")
        Long productId,

        @JsonProperty("destination_farm_id")
        @Schema(description = "ID trại lưu kho (null nếu ở kho cửa hàng)", example = "1")
        Long destinationFarmId,

        @JsonProperty("manufacture_date")
        @Schema(description = "Ngày sản xuất", example = "2026-11-01")
        LocalDate manufactureDate,

        @JsonProperty("expiry_date")
        @Schema(description = "Hạn sử dụng", example = "2027-01-01")
        LocalDate expiryDate,

        @JsonProperty("qty_remaining")
        @Schema(description = "Số lượng tồn còn lại của lô (bao)", example = "45")
        Long qtyRemaining,

        @JsonProperty("days_left")
        @Schema(description = "Số ngày còn lại đến hạn sử dụng", example = "24")
        Long daysLeft,

        @JsonProperty("initial_qty")
        @Schema(description = "Số lượng nhập ban đầu (bao)", example = "50")
        Integer initialQty,

        @JsonProperty("unit_cost")
        @Schema(description = "Đơn giá nhập thực tế của lô (VNĐ)", example = "400000")
        Long unitCost,

        @JsonProperty("product_code")
        @Schema(description = "Mã sản phẩm", example = "CAM-01")
        String productCode,

        @JsonProperty("product_name")
        @Schema(description = "Tên sản phẩm", example = "Cám heo con tập ăn")
        String productName,

        @JsonProperty("unit_weight_kg")
        @Schema(description = "Khối lượng mỗi bao (kg)", example = "25.00")
        BigDecimal unitWeightKg,

        @JsonProperty("supplier_name")
        @Schema(description = "Tên nhà cung cấp", example = "CP Việt Nam")
        String supplierName,

        @JsonProperty("location_name")
        @Schema(description = "Tên vị trí lưu kho", example = "Kho Cửa hàng")
        String locationName
) {
}
