package com.pigit.farm.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả ghi nhận cho ăn")
public record LogFeedResponse(
        @Schema(description = "ID nhật ký cho ăn vừa tạo", example = "25")
        Long usageId,

        @Schema(description = "Thông báo kết quả", example = "Đã ghi nhận cho ăn 4 bao cám và trừ tồn kho!")
        String message
) {
}
