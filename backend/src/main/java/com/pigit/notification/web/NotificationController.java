package com.pigit.notification.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.notification.application.NotificationInboxService;
import com.pigit.notification.application.SseHub;
import com.pigit.notification.web.dto.NotificationDtos.NotificationItem;
import com.pigit.shared.web.dto.MessageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Tag(name = "Notifications", description = "Hộp thông báo và SSE stream.")
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationInboxService notificationInboxService;
    private final SseHub sseHub;

    public NotificationController(NotificationInboxService notificationInboxService, SseHub sseHub) {
        this.notificationInboxService = notificationInboxService;
        this.sseHub = sseHub;
    }

    @GetMapping
    public List<NotificationItem> myNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationInboxService.listForUser(principal.userId());
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal UserPrincipal principal) {
        return sseHub.subscribe(principal.userId());
    }

    @PostMapping("/read-all")
    public MessageResponse markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationInboxService.markAllRead(principal.userId());
    }

    @PatchMapping("/{id}/read")
    public MessageResponse markOneRead(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return notificationInboxService.markOneRead(principal.userId(), id);
    }
}