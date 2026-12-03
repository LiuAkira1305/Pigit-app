package com.farm.management.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void log(Long userId, String action, String tableName, Long recordId, String ipAddress) {
        jdbc.update(
                """
                INSERT INTO audit_logs (user_id, action, table_name, record_id, ip_address)
                VALUES (?, ?, ?, ?, ?)
                """,
                userId, action, tableName, recordId, ipAddress
        );
    }

    public void notifyAdmin(String type, String title, String refType, Long refId) {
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
