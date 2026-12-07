package com.pigit.warehouse.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả thao tác nghiệp vụ kho")
public record WarehouseActionResponse(
        @Schema(description = "Thông báo kết quả", example = "Đã chuyển 20 bao cám về kho trại thành công!")
        String message
) {
}
