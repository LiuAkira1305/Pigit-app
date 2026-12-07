package com.pigit.notification.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả thao tác trên thông báo")
public record NotificationActionResponse(
        @Schema(description = "Thông báo kết quả", example = "Đã đánh dấu đã đọc tất cả.")
        String message
) {
}
