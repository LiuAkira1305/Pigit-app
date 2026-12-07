package com.pigit.farm.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả chốt xuất chuồng bán heo")
public record HarvestResponse(
        @Schema(description = "ID phiếu xuất bán heo", example = "8")
        Long saleId,

        @Schema(description = "Tổng doanh thu bán heo (VNĐ)", example = "71400000")
        Long revenue,

        @Schema(description = "Thông báo kết quả", example = "Đã chốt xuất chuồng 10 con heo thành công!")
        String message
) {
}
