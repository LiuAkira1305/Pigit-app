package com.pigit.farm.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả xử lý cảnh báo sức khỏe đàn heo")
public record ResolveHealthResponse(
        @Schema(description = "Thông báo kết quả", example = "Đã lưu phác đồ điều trị và cộng chi phí thuốc vào sổ trại!")
        String message
) {
}
