package com.pigit.notification.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.notification.application.NotificationInboxService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class NotificationController {

    private final NotificationInboxService notificationInboxService;

    public NotificationController(NotificationInboxService notificationInboxService) {
        this.notificationInboxService = notificationInboxService;
    }

    @GetMapping("/notifications")
    public List<Map<String, Object>> myNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationInboxService.listForUser(principal.userId());
    }

    @PostMapping("/notifications/read-all")
    public Map<String, Object> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        return notificationInboxService.markAllRead(principal.userId());
    }

    @PatchMapping("/notifications/{id}/read")
    public Map<String, Object> markOneRead(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return notificationInboxService.markOneRead(principal.userId(), id);
    }
}