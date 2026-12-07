package com.pigit.identity.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record HealthResponse(
        @Schema(description = "Trạng thái ứng dụng", example = "UP")
        String status,
        @Schema(description = "Trạng thái kết nối cơ sở dữ liệu", example = "CONNECTED")
        String database
) {
}
