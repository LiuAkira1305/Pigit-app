package com.pigit.notification.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Thông tin chi tiết một thông báo trong hộp thư")
public record NotificationItemResponse(
        @JsonProperty("notification_id")
        @Schema(description = "ID thông báo", example = "12")
        Long notificationId,

        @JsonProperty("type")
        @Schema(description = "Loại thông báo", example = "ORDER_AWAITING_CONFIRM")
        String type,

        @JsonProperty("title")
        @Schema(description = "Nội dung tiêu đề thông báo", example = "Đơn hàng #15 đang chờ xác nhận")
        String title,

        @JsonProperty("ref_type")
        @Schema(description = "Loại đối tượng tham chiếu", example = "ORDER")
        String refType,

        @JsonProperty("ref_id")
        @Schema(description = "ID đối tượng tham chiếu", example = "15")
        Long refId,

        @JsonProperty("is_read")
        @Schema(description = "Trạng thái đã đọc", example = "false")
        Boolean isRead,

        @JsonProperty("created_at")
        @Schema(description = "Thời điểm tạo thông báo (UTC)")
        LocalDateTime createdAt
) {
}
