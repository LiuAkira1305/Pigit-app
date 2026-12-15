package com.pigit.identity.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pigit.identity.domain.AuditLog;
import com.pigit.shared.time.BusinessClock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SecurityAuditService {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final BusinessClock clock;

    public SecurityAuditService(
            AuditLogRepository auditLogRepository,
            ObjectMapper objectMapper,
            BusinessClock clock
    ) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public void log(Long userId, String action, String tableName, Long recordId, String ipAddress) {
        log(userId, action, tableName, recordId, null, null, ipAddress);
    }

    public void log(
            Long userId,
            String action,
            String tableName,
            Long recordId,
            Object oldValues,
            Object newValues,
            String ipAddress
    ) {
        AuditLog entry = AuditLog.record(
                userId,
                action,
                tableName,
                recordId,
                toJson(oldValues),
                toJson(newValues),
                ipAddress,
                clock.now()
        );
        auditLogRepository.save(entry);
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize audit payload to JSON: {}", e.getMessage());
            return null;
        }
    }
}
