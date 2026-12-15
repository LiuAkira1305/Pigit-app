package com.pigit.identity.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Append-only security audit log entry (Section 1.9 & 1.10).
 */
@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "table_name", length = 64)
    private String tableName;

    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "old_values", columnDefinition = "json")
    private String oldValues;

    @Column(name = "new_values", columnDefinition = "json")
    private String newValues;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditLog() {
    }

    public static AuditLog record(
            Long userId,
            String action,
            String tableName,
            Long recordId,
            String oldValuesJson,
            String newValuesJson,
            String ipAddress,
            Instant now
    ) {
        AuditLog log = new AuditLog();
        log.userId = userId;
        log.action = action;
        log.tableName = tableName;
        log.recordId = recordId;
        log.oldValues = oldValuesJson;
        log.newValues = newValuesJson;
        log.ipAddress = ipAddress;
        log.createdAt = now;
        return log;
    }

    public Long getAuditId() {
        return auditId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getAction() {
        return action;
    }

    public String getTableName() {
        return tableName;
    }

    public Long getRecordId() {
        return recordId;
    }

    public String getOldValues() {
        return oldValues;
    }

    public String getNewValues() {
        return newValues;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
