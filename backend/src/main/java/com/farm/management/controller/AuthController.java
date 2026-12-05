package com.farm.management.controller;

import com.farm.management.security.JwtService;
import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Quản lý đăng nhập, đăng xuất, hồ sơ cá nhân và đổi mật khẩu")
public class AuthController {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập hệ thống", description = "Đăng nhập bằng số điện thoại hoặc email và mật khẩu để nhận JWT token")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String identifier = body.getOrDefault("identifier", body.getOrDefault("email", "")).trim();
        String password = body.getOrDefault("password", "");
        String ip = request.getRemoteAddr();

        if (identifier.isEmpty() || password.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Vui lòng nhập số điện thoại/email và mật khẩu."));
        }

        // Allow convenient alias 'admin' -> admin@pigit.vn
        String normalized = "admin".equalsIgnoreCase(identifier) ? "admin@pigit.vn" : identifier;

        List<Map<String, Object>> rows = jdbc.queryForList(
                """
                SELECT u.user_id, u.full_name, u.phone, u.email, u.password_hash,
                       u.is_active, u.failed_login_attempts, u.locked_until,
                       r.role_code, r.role_name
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE u.phone = ? OR LOWER(u.email) = LOWER(?)
                LIMIT 1
                """,
                normalized, normalized
        );

        if (rows.isEmpty()) {
            auditService.log(null, "LOGIN_FAILED", "users", null, ip);
            return ResponseEntity.status(401).body(Map.of("error", "Tài khoản hoặc mật khẩu không đúng."));
        }

        Map<String, Object> user = rows.get(0);
        Long userId = ((Number) user.get("user_id")).longValue();
        boolean isActive = Boolean.TRUE.equals(user.get("is_active"));
        if (!isActive) {
            auditService.log(userId, "LOGIN_BLOCKED_INACTIVE", "users", userId, ip);
            return ResponseEntity.status(403).body(Map.of("error", "Tài khoản đang bị tạm khóa. Vui lòng liên hệ chủ đại lý."));
        }

        Object lockedUntilObj = user.get("locked_until");
        if (lockedUntilObj instanceof Timestamp ts && ts.toInstant().isAfter(Instant.now())) {
            auditService.log(userId, "LOGIN_BLOCKED_LOCKED", "users", userId, ip);
            return ResponseEntity.status(423).body(Map.of(
                    "error", "Tài khoản tạm khóa 15 phút do nhập sai mật khẩu quá 5 lần. Vui lòng thử lại sau."
            ));
        }

        String hash = (String) user.get("password_hash");
        if (!passwordEncoder.matches(password, hash)) {
            int attempts = ((Number) user.get("failed_login_attempts")).intValue() + 1;
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                jdbc.update(
                        "UPDATE users SET failed_login_attempts = ?, locked_until = DATE_ADD(UTC_TIMESTAMP(), INTERVAL ? MINUTE) WHERE user_id = ?",
                        attempts, LOCK_MINUTES, userId
                );
            } else {
                jdbc.update("UPDATE users SET failed_login_attempts = ? WHERE user_id = ?", attempts, userId);
            }
            auditService.log(userId, "LOGIN_FAILED", "users", userId, ip);
            int remaining = Math.max(0, MAX_FAILED_ATTEMPTS - attempts);
            String msg = remaining == 0
                    ? "Sai mật khẩu 5 lần liên tiếp. Tài khoản đã bị tạm khóa 15 phút."
                    : "Mật khẩu chưa đúng. Bạn còn " + remaining + " lần thử.";
            return ResponseEntity.status(401).body(Map.of("error", msg));
        }

        // Login succeeded -> reset failure counter and record last_login_at
        jdbc.update(
                "UPDATE users SET failed_login_attempts = 0, locked_until = NULL, last_login_at = UTC_TIMESTAMP() WHERE user_id = ?",
                userId
        );
        auditService.log(userId, "LOGIN_SUCCESS", "users", userId, ip);

        UserPrincipal principal = new UserPrincipal(
                userId,
                (String) user.get("phone"),
                (String) user.get("full_name"),
                (String) user.get("role_code"),
                (String) user.get("role_name"),
                true
        );

        String token = jwtService.generateToken(principal);
        ResponseCookie cookie = ResponseCookie.from("pigit_token", token)
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofHours(24))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        Map<String, Object> profile = buildProfile(principal, (String) user.get("email"));
        return ResponseEntity.ok(Map.of("token", token, "user", profile));
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất hệ thống", description = "Xóa cookie phiên đăng nhập pigit_token")
    public ResponseEntity<Map<String, Object>> logout(HttpServletResponse response) {
        ResponseCookie clear = ResponseCookie.from("pigit_token", "")
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, clear.toString());
        return ResponseEntity.ok(Map.of("message", "Đã đăng xuất."));
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản đang đăng nhập", description = "Cần truyền kèm Bearer JWT Token ở Header hoặc cookie phiên")
    public Map<String, Object> me(@AuthenticationPrincipal UserPrincipal principal) {
        String email = jdbc.queryForObject("SELECT email FROM users WHERE user_id = ?", String.class, principal.userId());
        return buildProfile(principal, email);
    }

    @PutMapping("/profile")
    @Operation(summary = "Cập nhật hồ sơ cá nhân", description = "Cập nhật họ tên và email của người dùng đang đăng nhập")
    public Map<String, Object> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body
    ) {
        String fullName = body.getOrDefault("name", principal.fullName()).trim();
        String email = body.getOrDefault("email", "").trim();
        if (fullName.isEmpty()) {
            throw new IllegalArgumentException("Họ tên không được để trống.");
        }
        jdbc.update("UPDATE users SET full_name = ?, email = ? WHERE user_id = ?",
                fullName, email.isEmpty() ? null : email, principal.userId());
        return Map.of("message", "Đã cập nhật hồ sơ thành công.", "name", fullName, "email", email);
    }

    @PutMapping("/password")
    @Operation(summary = "Đổi mật khẩu", description = "Đổi mật khẩu cho người dùng đang đăng nhập")
    public Map<String, Object> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        String current = body.getOrDefault("currentPassword", "");
        String next = body.getOrDefault("newPassword", "");
        if (next.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        String hash = jdbc.queryForObject("SELECT password_hash FROM users WHERE user_id = ?", String.class, principal.userId());
        if (!passwordEncoder.matches(current, hash)) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        }
        jdbc.update("UPDATE users SET password_hash = ? WHERE user_id = ?",
                passwordEncoder.encode(next), principal.userId());
        auditService.log(principal.userId(), "PASSWORD_CHANGED", "users", principal.userId(), request.getRemoteAddr());
        return Map.of("message", "Đã đổi mật khẩu thành công.");
    }

    private Map<String, Object> buildProfile(UserPrincipal p, String email) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", p.userId());
        m.put("id", "PIGIT-" + String.format("%03d", p.userId()));
        m.put("name", p.fullName());
        m.put("phone", p.phone());
        m.put("email", email != null ? email : "");
        m.put("roleCode", p.roleCode());
        m.put("role", p.roleName());
        m.put("avatarText", p.fullName().isEmpty() ? "P" : p.fullName().substring(0, 1).toUpperCase());
        m.put("defaultRoute", defaultRouteForRole(p.roleCode()));
        return m;
    }

    private String defaultRouteForRole(String roleCode) {
        return switch (roleCode) {
            case "ADMIN" -> "/admin/menu";
            case "SENIOR_STAFF" -> "/admin/pos";
            case "COMPANY_STAFF" -> "/admin/pos";
            case "FARM_STAFF" -> "/admin/farm-ops";
            case "SHIPPER" -> "/admin/delivery";
            case "CUSTOMER" -> "/admin/portal";
            default -> "/admin";
        };
    }
}
