package com.pigit.notification.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NotificationInboxService {

    private final JdbcTemplate jdbc;

    public NotificationInboxService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> listForUser(Long userId) {
        return jdbc.queryForList("""
            SELECT notification_id, type, title, ref_type, ref_id, is_read, created_at
            FROM notifications
            WHERE user_id = ?
            ORDER BY created_at DESC
            LIMIT 25
        """, userId);
    }

    public Map<String, Object> markAllRead(Long userId) {
        jdbc.update("UPDATE notifications SET is_read = TRUE, read_at = UTC_TIMESTAMP() WHERE user_id = ? AND is_read = FALSE",
                userId);
        return Map.of("message", "Đã đánh dấu đã đọc tất cả.");
    }

    public Map<String, Object> markOneRead(Long userId, Long notificationId) {
        jdbc.update("UPDATE notifications SET is_read = TRUE, read_at = UTC_TIMESTAMP() WHERE notification_id = ? AND user_id = ?",
                notificationId, userId);
        return Map.of("message", "Đã xem thông báo.");
    }
}