package com.pigit.notification.application;

import com.pigit.identity.IdentityApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persists inbox rows and fans out SSE — used by module listeners and NotificationApi.
 */
@Service
public class NotificationDispatchService {

    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;
    private final SseHub sseHub;

    public NotificationDispatchService(JdbcTemplate jdbc, IdentityApi identityApi, SseHub sseHub) {
        this.jdbc = jdbc;
        this.identityApi = identityApi;
        this.sseHub = sseHub;
    }

    @Transactional
    public void notifyAdmins(String type, String title, String refType, Long refId) {
        for (Long adminId : identityApi.listAdminUserIds()) {
            notifyUser(adminId, type, title, refType, refId);
        }
    }

    /**
     * Anti-spam: skip if the same (user, type, refType, refId) was already created today (Asia/Ho_Chi_Minh calendar day via CURDATE with session TZ — DB is UTC so we use CONVERT_TZ).
     */
    @Transactional
    public void notifyAdminsOncePerDay(String type, String title, String refType, Long refId) {
        for (Long adminId : identityApi.listAdminUserIds()) {
            if (alreadyNotifiedToday(adminId, type, refType, refId)) {
                continue;
            }
            notifyUser(adminId, type, title, refType, refId);
        }
    }

    @Transactional
    public void notifyUser(Long userId, String type, String title, String refType, Long refId) {
        jdbc.update("""
                INSERT INTO notifications (user_id, type, title, ref_type, ref_id)
                VALUES (?, ?, ?, ?, ?)
                """, userId, type, title, refType, refId);
        Long notificationId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notificationId", notificationId);
        payload.put("type", type);
        payload.put("title", title);
        payload.put("refType", refType);
        payload.put("refId", refId);
        payload.put("isRead", false);
        sseHub.sendToUser(userId, "notification", payload);
    }

    private boolean alreadyNotifiedToday(Long userId, String type, String refType, Long refId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM notifications
                WHERE user_id = ?
                  AND type = ?
                  AND COALESCE(ref_type, '') = COALESCE(?, '')
                  AND COALESCE(ref_id, -1) = COALESCE(?, -1)
                  AND DATE(CONVERT_TZ(created_at, '+00:00', '+07:00')) = DATE(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '+07:00'))
                """, Integer.class, userId, type, refType, refId);
        return count != null && count > 0;
    }

    public List<Long> listAdminIds() {
        return identityApi.listAdminUserIds();
    }
}
