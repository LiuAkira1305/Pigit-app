package com.pigit.warehouse.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Dữ liệu tổng quan kho hàng, lô nhập và danh mục liên quan")
public record WarehouseOverviewResponse(
        @Schema(description = "Danh sách sản phẩm và tồn kho hiện tại")
        List<ProductOverviewItemResponse> products,

        @Schema(description = "Danh sách lô hàng còn tồn và hạn sử dụng")
        List<LotOverviewItemResponse> lots,

        @Schema(description = "Danh sách danh mục sản phẩm")
        List<CategoryOptionResponse> categories,

        @Schema(description = "Danh sách nhà cung cấp")
        List<SupplierOptionResponse> suppliers,

        @Schema(description = "Danh sách trang trại đang hoạt động")
        List<FarmOptionResponse> farms
) {
}
