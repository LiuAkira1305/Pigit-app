package com.pigit.notification.application;

import com.pigit.notification.web.dto.NotificationDtos.NotificationItem;
import com.pigit.shared.web.dto.MessageResponse;
import com.pigit.shared.web.jdbc.JdbcRows;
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

    public List<NotificationItem> listForUser(Long userId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT notification_id, type, title, ref_type, ref_id, is_read, created_at
            FROM notifications
            WHERE user_id = ?
            ORDER BY created_at DESC
            LIMIT 25
        """, userId);
        return JdbcRows.many(rows, NotificationItem.class);
    }

    public MessageResponse markAllRead(Long userId) {
        jdbc.update("UPDATE notifications SET is_read = TRUE, read_at = UTC_TIMESTAMP() WHERE user_id = ? AND is_read = FALSE",
                userId);
        return new MessageResponse("Đã đánh dấu đã đọc tất cả.");
    }

    public MessageResponse markOneRead(Long userId, Long notificationId) {
        jdbc.update("UPDATE notifications SET is_read = TRUE, read_at = UTC_TIMESTAMP() WHERE notification_id = ? AND user_id = ?",
                notificationId, userId);
        return new MessageResponse("Đã xem thông báo.");
    }
}