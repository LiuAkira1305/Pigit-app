package com.pigit.identity.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record MessageResponse(
        @Schema(description = "Thông báo kết quả thao tác", example = "Đã đổi mật khẩu thành công.")
        String message
) {
}
