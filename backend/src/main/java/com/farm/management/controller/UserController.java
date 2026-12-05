package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class UserController {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserController(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> listUsers() {
        return jdbc.queryForList("""
            SELECT u.user_id, u.full_name, u.phone, u.email, u.is_active,
                   u.failed_login_attempts, u.locked_until, u.last_login_at, u.created_at,
                   r.role_id, r.role_code, r.role_name
            FROM users u
            JOIN roles r ON r.role_id = u.role_id
            ORDER BY u.role_id ASC, u.user_id ASC
        """);
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> createUser(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String fullName = String.valueOf(body.getOrDefault("name", "")).trim();
        String phone = String.valueOf(body.getOrDefault("phone", "")).trim();
        String email = String.valueOf(body.getOrDefault("email", "")).trim();
        String roleCode = String.valueOf(body.getOrDefault("roleCode", "COMPANY_STAFF")).trim();
        String rawPassword = String.valueOf(body.getOrDefault("password", "123456"));

        if (fullName.isEmpty() || phone.isEmpty()) {
            throw new IllegalArgumentException("Họ tên và số điện thoại là bắt buộc.");
        }

        List<Integer> roleIds = jdbc.queryForList("SELECT role_id FROM roles WHERE role_code = ?", Integer.class, roleCode);
        if (roleIds.isEmpty()) {
            throw new IllegalArgumentException("Vai trò không hợp lệ: " + roleCode);
        }

        jdbc.update(
                "INSERT INTO users (role_id, full_name, phone, email, password_hash, is_active) VALUES (?, ?, ?, ?, ?, TRUE)",
                roleIds.get(0), fullName, phone, email.isEmpty() ? null : email, passwordEncoder.encode(rawPassword)
        );
        Long newId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        auditService.log(admin.userId(), "CREATE_USER", "users", newId, request.getRemoteAddr());
        return Map.of("userId", newId, "message", "Đã tạo tài khoản thành công.");
    }

    @PatchMapping("/users/{id}/toggle-active")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> toggleActive(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        if (admin.userId().equals(id)) {
            throw new IllegalArgumentException("Không thể tự khóa tài khoản Quản trị đang đăng nhập.");
        }
        Boolean active = jdbc.queryForObject("SELECT is_active FROM users WHERE user_id = ?", Boolean.class, id);
        boolean next = !Boolean.TRUE.equals(active);
        jdbc.update("UPDATE users SET is_active = ?, failed_login_attempts = 0, locked_until = NULL WHERE user_id = ?", next, id);
        auditService.log(admin.userId(), next ? "UNLOCK_USER" : "LOCK_USER", "users", id, request.getRemoteAddr());
        return Map.of("userId", id, "isActive", next, "message", next ? "Đã mở khóa tài khoản." : "Đã tạm khóa tài khoản.");
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> resetPassword(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        jdbc.update("UPDATE users SET password_hash = ?, failed_login_attempts = 0, locked_until = NULL WHERE user_id = ?",
                passwordEncoder.encode("123456"), id);
        auditService.log(admin.userId(), "RESET_PASSWORD", "users", id, request.getRemoteAddr());
        return Map.of("message", "Đã đặt lại mật khẩu mặc định (123456).");
    }

    @GetMapping("/notifications")
    public List<Map<String, Object>> myNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        return jdbc.queryForList("""
            SELECT notification_id, type, title, ref_type, ref_id, is_read, created_at
            FROM notifications
            WHERE user_id = ?
            ORDER BY created_at DESC
            LIMIT 25
        """, principal.userId());
    }

    @PostMapping("/notifications/read-all")
    public Map<String, Object> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        jdbc.update("UPDATE notifications SET is_read = TRUE, read_at = UTC_TIMESTAMP() WHERE user_id = ? AND is_read = FALSE",
                principal.userId());
        return Map.of("message", "Đã đánh dấu đã đọc tất cả.");
    }

    @PatchMapping("/notifications/{id}/read")
    public Map<String, Object> markOneRead(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        jdbc.update("UPDATE notifications SET is_read = TRUE, read_at = UTC_TIMESTAMP() WHERE notification_id = ? AND user_id = ?",
                id, principal.userId());
        return Map.of("message", "Đã xem thông báo.");
    }
}
