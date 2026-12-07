package com.pigit.farm.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả gửi báo cáo sức khỏe đàn heo")
public record ReportHealthResponse(
        @Schema(description = "ID báo cáo sức khỏe (0 nếu chỉ ghi nhận heo hao hụt)", example = "5")
        Long healthId,

        @Schema(description = "Thông báo kết quả", example = "Đã gửi báo cáo sức khỏe đàn heo về chủ trại!")
        String message
) {
}
