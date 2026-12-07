package com.pigit.notification.application;

import com.pigit.notification.NotificationApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationApiImpl implements NotificationApi {

    private final JdbcTemplate jdbc;

    public NotificationApiImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void notifyAdmins(String type, String title, String refType, Long refId) {
        jdbc.update(
                """
                INSERT INTO notifications (user_id, type, title, ref_type, ref_id)
                SELECT user_id, ?, ?, ?, ?
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE r.role_code = 'ADMIN' AND u.is_active = TRUE
                """,
                type, title, refType, refId
        );
    }
}