package com.farm.management.service.impl;

import com.farm.management.dto.request.ChangePasswordRequest;
import com.farm.management.dto.request.LoginRequest;
import com.farm.management.dto.request.UpdateProfileRequest;
import com.farm.management.dto.response.LoginResponse;
import com.farm.management.dto.response.MessageResponse;
import com.farm.management.dto.response.UpdateProfileResponse;
import com.farm.management.dto.response.UserProfileResponse;
import com.farm.management.exception.AppException;
import com.farm.management.exception.ResourceNotFoundException;
import com.farm.management.repository.AuthJdbcRepository;
import com.farm.management.repository.AuthJdbcRepository.AuthUserRow;
import com.farm.management.security.JwtService;
import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import com.farm.management.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final AuthJdbcRepository authJdbcRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Override
    @Transactional(noRollbackFor = AppException.class)
    public LoginResponse login(LoginRequest request, String ipAddress) {
        String identifier = request.resolveIdentifier();
        String password = Objects.requireNonNullElse(request.getPassword(), "");

        if (identifier.isEmpty() || password.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng nhập số điện thoại/email và mật khẩu.");
        }

        // Allow convenient alias 'admin' -> admin@pigit.vn
        String normalized = "admin".equalsIgnoreCase(identifier) ? "admin@pigit.vn" : identifier;

        AuthUserRow user = authJdbcRepository.findUserByIdentifier(normalized)
                .orElseThrow(() -> {
                    auditService.log(null, "LOGIN_FAILED", "users", null, ipAddress);
                    return new AppException(HttpStatus.UNAUTHORIZED, "Tài khoản hoặc mật khẩu không đúng.");
                });

        if (!user.active()) {
            auditService.log(user.userId(), "LOGIN_BLOCKED_INACTIVE", "users", user.userId(), ipAddress);
            throw new AppException(HttpStatus.FORBIDDEN, "Tài khoản đang bị tạm khóa. Vui lòng liên hệ chủ đại lý.");
        }

        if (user.lockedUntil() != null && user.lockedUntil().isAfter(Instant.now())) {
            auditService.log(user.userId(), "LOGIN_BLOCKED_LOCKED", "users", user.userId(), ipAddress);
            throw new AppException(
                    HttpStatus.LOCKED,
                    "Tài khoản tạm khóa 15 phút do nhập sai mật khẩu quá 5 lần. Vui lòng thử lại sau."
            );
        }

        if (!passwordEncoder.matches(password, user.passwordHash())) {
            int attempts = user.failedLoginAttempts() + 1;
            authJdbcRepository.updateFailedAttempts(
                    user.userId(),
                    attempts,
                    LOCK_MINUTES,
                    attempts >= MAX_FAILED_ATTEMPTS
            );
            auditService.log(user.userId(), "LOGIN_FAILED", "users", user.userId(), ipAddress);

            int remaining = Math.max(0, MAX_FAILED_ATTEMPTS - attempts);
            String msg = remaining == 0
                    ? "Sai mật khẩu 5 lần liên tiếp. Tài khoản đã bị tạm khóa 15 phút."
                    : "Mật khẩu chưa đúng. Bạn còn " + remaining + " lần thử.";
            throw new AppException(HttpStatus.UNAUTHORIZED, msg);
        }

        authJdbcRepository.resetLoginSuccess(user.userId());
        auditService.log(user.userId(), "LOGIN_SUCCESS", "users", user.userId(), ipAddress);

        UserPrincipal principal = new UserPrincipal(
                user.userId(),
                user.phone(),
                user.fullName(),
                user.roleCode(),
                user.roleName(),
                true
        );

        String token = jwtService.generateToken(principal);
        UserProfileResponse profile = buildProfile(principal, user.email());

        return LoginResponse.builder()
                .token(token)
                .user(profile)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse me(UserPrincipal principal) {
        String email = authJdbcRepository.findEmailByUserId(principal.userId()).orElse(null);
        return buildProfile(principal, email);
    }

    @Override
    @Transactional
    public UpdateProfileResponse updateProfile(UserPrincipal principal, UpdateProfileRequest request) {
        String fullName = request.getName() != null ? request.getName().trim() : "";
        if (fullName.isEmpty()) {
            throw new IllegalArgumentException("Họ tên không được để trống.");
        }

        String email = request.getEmail() != null ? request.getEmail().trim() : "";
        authJdbcRepository.updateProfile(principal.userId(), fullName, email.isEmpty() ? null : email);

        return UpdateProfileResponse.builder()
                .message("Đã cập nhật hồ sơ thành công.")
                .name(fullName)
                .email(email)
                .build();
    }

    @Override
    @Transactional
    public MessageResponse changePassword(UserPrincipal principal, ChangePasswordRequest request, String ipAddress) {
        String current = Objects.requireNonNullElse(request.getCurrentPassword(), "");
        String next = Objects.requireNonNullElse(request.getNewPassword(), "");

        if (next.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }

        String hash = authJdbcRepository.findPasswordHashByUserId(principal.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng."));

        if (!passwordEncoder.matches(current, hash)) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        }

        authJdbcRepository.updatePassword(principal.userId(), passwordEncoder.encode(next));
        auditService.log(principal.userId(), "PASSWORD_CHANGED", "users", principal.userId(), ipAddress);

        return MessageResponse.builder()
                .message("Đã đổi mật khẩu thành công.")
                .build();
    }

    private UserProfileResponse buildProfile(UserPrincipal p, String email) {
        String fullName = p.fullName() != null ? p.fullName() : "";
        return UserProfileResponse.builder()
                .userId(p.userId())
                .id("PIGIT-" + String.format("%03d", p.userId()))
                .name(fullName)
                .phone(p.phone())
                .email(email != null ? email : "")
                .roleCode(p.roleCode())
                .role(p.roleName())
                .avatarText(fullName.isEmpty() ? "P" : fullName.substring(0, 1).toUpperCase())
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
