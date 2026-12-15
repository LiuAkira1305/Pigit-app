package com.pigit.notification.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    @Schema(description = "Thông báo trong hộp thư người dùng.")
    public record NotificationItem(
            Long notificationId,
            String type,
            String title,
            String refType,
            Long refId,
            Boolean isRead,
            Instant createdAt
    ) {
    }
}