package com.farm.management.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AuthJdbcRepository {

    private final JdbcTemplate jdbc;

    public record AuthUserRow(
            Long userId,
            String fullName,
            String phone,
            String email,
            String passwordHash,
            boolean active,
            int failedLoginAttempts,
            Instant lockedUntil,
            String roleCode,
            String roleName
    ) {}

    public Optional<AuthUserRow> findUserByIdentifier(String normalizedIdentifier) {
        List<AuthUserRow> rows = jdbc.query(
                """
                SELECT u.user_id, u.full_name, u.phone, u.email, u.password_hash,
                    u.is_active, u.failed_login_attempts, u.locked_until,
                    r.role_code, r.role_name
                FROM users u
                JOIN roles r ON r.role_id = u.role_id
                WHERE u.phone = ? OR LOWER(u.email) = LOWER(?)
                LIMIT 1
                """,
                (rs, rowNum) -> {
                    Timestamp lockedTs = rs.getTimestamp("locked_until");
                    return new AuthUserRow(
                            rs.getLong("user_id"),
                            rs.getString("full_name"),
                            rs.getString("phone"),
                            rs.getString("email"),
                            rs.getString("password_hash"),
                            rs.getBoolean("is_active"),
                            rs.getInt("failed_login_attempts"),
                            lockedTs != null ? lockedTs.toInstant() : null,
                            rs.getString("role_code"),
                            rs.getString("role_name")
                    );
                },
                normalizedIdentifier,
                normalizedIdentifier
        );
        return rows.stream().findFirst();
    }

    public void updateFailedAttempts(Long userId, int attempts, int lockMinutes, boolean lockAccount) {
        if (lockAccount) {
            jdbc.update(
                    "UPDATE users SET failed_login_attempts = ?, locked_until = DATE_ADD(UTC_TIMESTAMP(), INTERVAL ? MINUTE) WHERE user_id = ?",
                    attempts, lockMinutes, userId
            );
        } else {
            jdbc.update(
                    "UPDATE users SET failed_login_attempts = ? WHERE user_id = ?",
                    attempts, userId
            );
        }
    }

    public void resetLoginSuccess(Long userId) {
        jdbc.update(
                "UPDATE users SET failed_login_attempts = 0, locked_until = NULL, last_login_at = UTC_TIMESTAMP() WHERE user_id = ?",
                userId
        );
    }

    public Optional<String> findEmailByUserId(Long userId) {
        List<String> rows = jdbc.query(
                "SELECT email FROM users WHERE user_id = ?",
                (rs, rowNum) -> rs.getString("email"),
                userId
        );
        return rows.stream().findFirst();
    }

    public Optional<String> findPasswordHashByUserId(Long userId) {
        List<String> rows = jdbc.query(
                "SELECT password_hash FROM users WHERE user_id = ?",
                (rs, rowNum) -> rs.getString("password_hash"),
                userId
        );
        return rows.stream().findFirst();
    }

    public void updateProfile(Long userId, String fullName, String email) {
        jdbc.update(
                "UPDATE users SET full_name = ?, email = ? WHERE user_id = ?",
                fullName, email, userId
        );
    }

    public void updatePassword(Long userId, String encodedPassword) {
        jdbc.update(
                "UPDATE users SET password_hash = ? WHERE user_id = ?",
                encodedPassword, userId
        );
    }
}
