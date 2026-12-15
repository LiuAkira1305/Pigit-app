package com.pigit.shared.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thao tác thành công với thông báo ngắn.")
public record MessageResponse(
        @Schema(example = "Đã lưu thành công.") String message
) {
}