package com.pigit.identity.application;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.domain.User;
import com.pigit.identity.infrastructure.IdentityQueryRepository;
import com.pigit.identity.infrastructure.JwtService;
import com.pigit.identity.infrastructure.SecurityAuditService;
import com.pigit.identity.infrastructure.UserJpaRepository;
import com.pigit.identity.web.dto.request.ChangePasswordRequest;
import com.pigit.identity.web.dto.request.LoginRequest;
import com.pigit.identity.web.dto.request.UpdateProfileRequest;
import com.pigit.identity.web.dto.response.HealthResponse;
import com.pigit.identity.web.dto.response.LoginResponse;
import com.pigit.identity.web.dto.response.MessageResponse;
import com.pigit.identity.web.dto.response.UpdateProfileResponse;
import com.pigit.identity.web.dto.response.UserProfileResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final UserJpaRepository userRepository;
    private final IdentityQueryRepository identityQueryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SecurityAuditService auditService;

    public AuthService(
            UserJpaRepository userRepository,
            IdentityQueryRepository identityQueryRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            SecurityAuditService auditService
    ) {
        this.userRepository = userRepository;
        this.identityQueryRepository = identityQueryRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    public HealthResponse health() {
        boolean connected = identityQueryRepository.isDatabaseConnected();
        return new HealthResponse("UP", connected ? "CONNECTED" : "DOWN");
    }

    @Transactional
    public ResponseEntity<?> login(
            LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String identifier = body.resolveIdentifier();
        String password = body.getPassword();
        String ip = request.getRemoteAddr();

        String normalized = "admin".equalsIgnoreCase(identifier) ? "admin@pigit.vn" : identifier;
        Optional<User> userOpt = userRepository.findByPhoneOrEmailWithRole(normalized).stream().findFirst();

        if (userOpt.isEmpty()) {
            auditService.log(null, "LOGIN_FAILED", "users", null, ip);
            return ResponseEntity.status(401).body(Map.of("error", "Tài khoản hoặc mật khẩu không đúng."));
        }

        User user = userOpt.get();
        Long userId = user.getUserId();

        if (!user.isActive()) {
            auditService.log(userId, "LOGIN_BLOCKED_INACTIVE", "users", userId, ip);
            return ResponseEntity.status(403).body(Map.of("error", "Tài khoản đang bị tạm khóa. Vui lòng liên hệ chủ đại lý."));
        }

        Instant lockedUntil = user.getLockedUntil();
        if (lockedUntil != null && lockedUntil.isAfter(Instant.now())) {
            auditService.log(userId, "LOGIN_BLOCKED_LOCKED", "users", userId, ip);
            return ResponseEntity.status(423).body(Map.of(
                    "error", "Tài khoản tạm khóa 15 phút do nhập sai mật khẩu quá 5 lần. Vui lòng thử lại sau."
            ));
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(Instant.now().plus(Duration.ofMinutes(LOCK_MINUTES)));
            }
            userRepository.save(user);

            auditService.log(userId, "LOGIN_FAILED", "users", userId, ip);
            int remaining = Math.max(0, MAX_FAILED_ATTEMPTS - attempts);
            String msg = remaining == 0
                    ? "Sai mật khẩu 5 lần liên tiếp. Tài khoản đã bị tạm khóa 15 phút."
                    : "Mật khẩu chưa đúng. Bạn còn " + remaining + " lần thử.";
            return ResponseEntity.status(401).body(Map.of("error", msg));
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        auditService.log(userId, "LOGIN_SUCCESS", "users", userId, ip);

        UserPrincipal principal = new UserPrincipal(
                userId,
                user.getPhone(),
                user.getFullName(),
                user.getRole().getRoleCode(),
                user.getRole().getRoleName(),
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

        UserProfileResponse profile = buildProfile(principal, user.getEmail());
        return ResponseEntity.ok(LoginResponse.builder()
                .token(token)
                .user(profile)
                .build());
    }

    public MessageResponse logout(HttpServletResponse response) {
        ResponseCookie clear = ResponseCookie.from("pigit_token", "")
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, clear.toString());
        return new MessageResponse("Đã đăng xuất.");
    }

    @Transactional(readOnly = true)
    public UserProfileResponse me(UserPrincipal principal) {
        String email = userRepository.findById(principal.userId())
                .map(User::getEmail)
                .orElse(null);
        return buildProfile(principal, email);
    }

    @Transactional
    public UpdateProfileResponse updateProfile(UserPrincipal principal, UpdateProfileRequest body) {
        String fullName = body.getName().trim();
        String email = body.getEmail() != null ? body.getEmail().trim() : "";

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        user.setFullName(fullName);
        user.setEmail(email.isEmpty() ? null : email);
        userRepository.save(user);

        return new UpdateProfileResponse("Đã cập nhật hồ sơ thành công.", fullName, email);
    }

    @Transactional
    public MessageResponse changePassword(
            UserPrincipal principal,
            ChangePasswordRequest body,
            HttpServletRequest request
    ) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));

        if (!passwordEncoder.matches(body.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        }

        user.setPasswordHash(passwordEncoder.encode(body.getNewPassword()));
        userRepository.save(user);
        auditService.log(principal.userId(), "PASSWORD_CHANGED", "users", principal.userId(), request.getRemoteAddr());
        return new MessageResponse("Đã đổi mật khẩu thành công.");
    }

    private UserProfileResponse buildProfile(UserPrincipal p, String email) {
        String avatarText = p.fullName().isEmpty() ? "P" : p.fullName().substring(0, 1).toUpperCase();
        return UserProfileResponse.builder()
                .userId(p.userId())
                .id("PIGIT-" + String.format("%03d", p.userId()))
                .name(p.fullName())
                .phone(p.phone())
                .email(email != null ? email : "")
                .roleCode(p.roleCode())
                .role(p.roleName())
                .avatarText(avatarText)
                .defaultRoute(defaultRouteForRole(p.roleCode()))
                .build();
    }

    private String defaultRouteForRole(String roleCode) {
        return switch (roleCode) {
            case "ADMIN" -> "/admin/menu";
            case "SENIOR_STAFF", "COMPANY_STAFF" -> "/admin/pos";
            case "FARM_STAFF" -> "/admin/farm-ops";
            case "SHIPPER" -> "/admin/delivery";
            case "CUSTOMER" -> "/admin/portal";
            default -> "/admin";
        };
    }
}
