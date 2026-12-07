package com.pigit.identity.application;

import com.pigit.identity.IdentityApi;
import com.pigit.identity.infrastructure.SecurityAuditService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class IdentityApiImpl implements IdentityApi {

    private final JdbcTemplate jdbc;
    private final SecurityAuditService securityAuditService;

    public IdentityApiImpl(JdbcTemplate jdbc, SecurityAuditService securityAuditService) {
        this.jdbc = jdbc;
        this.securityAuditService = securityAuditService;
    }

    @Override
    public void audit(Long userId, String action, String table, Long recordId, String ip) {
        securityAuditService.log(userId, action, table, recordId, ip);
    }

    @Override
    public boolean isShipper(Long userId) {
        if (userId == null) {
            return false;
        }
        Integer count = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM users u
                JOIN roles r ON r.role_id = u.role_id
                WHERE u.user_id = ? AND r.role_code = 'SHIPPER' AND u.is_active = TRUE
                """,
                Integer.class,
                userId
        );
        return count != null && count > 0;
    }

    @Override
    public boolean userExists(Long userId) {
        if (userId == null) {
            return false;
        }
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE user_id = ?", Integer.class, userId);
        return count != null && count > 0;
    }

    @Override
    public Optional<IdentityApi.UserView> findUser(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        List<IdentityApi.UserView> rows = jdbc.query(
                """
                SELECT u.user_id, u.full_name, u.phone, u.email, r.role_code, r.role_name, u.is_active
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE u.user_id = ?
                """,
                (rs, rowNum) -> new IdentityApi.UserView(
                        rs.getLong("user_id"),
                        rs.getString("full_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("role_code"),
                        rs.getString("role_name"),
                        rs.getBoolean("is_active")
                ),
                id
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }
}