package com.pigit.identity.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class SecurityAuditService {

    private final JdbcTemplate jdbc;

    public SecurityAuditService(JdbcTemplate jdbc) {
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
}