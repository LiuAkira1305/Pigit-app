package com.pigit.support;

import com.pigit.identity.UserPrincipal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Map;

public final class TestAuthSupport {

    private TestAuthSupport() {
    }

    public static Authentication authForPhone(JdbcTemplate jdbc, String phone) {
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT u.user_id, u.phone, u.full_name, r.role_code, r.role_name, u.is_active
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE u.phone = ?
                """, phone);
        UserPrincipal principal = new UserPrincipal(
                ((Number) row.get("user_id")).longValue(),
                (String) row.get("phone"),
                (String) row.get("full_name"),
                (String) row.get("role_code"),
                (String) row.get("role_name"),
                Boolean.TRUE.equals(row.get("is_active"))
        );
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}