package com.pigit.notification.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.notification.application.NotificationInboxService;
import com.pigit.notification.web.dto.response.NotificationActionResponse;
import com.pigit.notification.web.dto.response.NotificationItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
@Tag(name = "Notifications", description = "Quản lý hộp thư thông báo hệ thống của người dùng")
public class NotificationController {

    private final NotificationInboxService notificationInboxService;

    public NotificationController(NotificationInboxService notificationInboxService) {
        this.notificationInboxService = notificationInboxService;
    }

    @GetMapping
    @Operation(
            summary = "Lấy danh sách thông báo của tôi",
            description = "Trả về tối đa 25 thông báo gần nhất của người dùng đang đăng nhập."
    )
    public List<NotificationItemResponse> myNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationInboxService.listForUser(principal.userId());
    }

    @PostMapping("/read-all")
    @Operation(
            summary = "Đánh dấu đã đọc tất cả thông báo",
            description = "Cập nhật toàn bộ thông báo chưa đọc của người dùng hiện tại sang trạng thái đã đọc."
    )
    public NotificationActionResponse markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationInboxService.markAllRead(principal.userId());
    }

    @PatchMapping("/{id}/read")
    @Operation(
            summary = "Đánh dấu đã đọc một thông báo",
            description = "Đánh dấu một thông báo cụ thể thuộc về người dùng hiện tại là đã đọc."
    )
    public NotificationActionResponse markOneRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @Parameter(description = "ID thông báo", example = "12") @PathVariable Long id
    ) {
        return notificationInboxService.markOneRead(principal.userId(), id);
    }
}
