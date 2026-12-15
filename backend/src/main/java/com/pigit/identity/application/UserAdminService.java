package com.pigit.identity.application;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.domain.Role;
import com.pigit.identity.domain.User;
import com.pigit.identity.infrastructure.RefreshTokenRepository;
import com.pigit.identity.infrastructure.RoleRepository;
import com.pigit.identity.infrastructure.SecurityAuditService;
import com.pigit.identity.infrastructure.UserRepository;
import com.pigit.identity.web.dto.UserDtos.*;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.ports.EmployeeFarmPort;
import com.pigit.shared.time.BusinessClock;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.*;

@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditService auditService;
    private final BusinessClock clock;
    private final EmployeeFarmPort employeeFarmPort;

    public UserAdminService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            SecurityAuditService auditService,
            BusinessClock clock,
            EmployeeFarmPort employeeFarmPort
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.clock = clock;
        this.employeeFarmPort = employeeFarmPort;
    }

    public List<UserSummaryResponse> listUsers() {
        List<User> users = userRepository.findAllWithRoleOrdered();
        Map<Long, List<Long>> farmsByUser = employeeFarmPort.listAllUserFarmIds();
        return users.stream()
                .map(u -> toSummary(u, farmsByUser.getOrDefault(u.getUserId(), List.of())))
                .toList();
    }

    @Transactional
    public UserIdMessageResponse createUser(UserPrincipal admin, CreateUserRequest body, HttpServletRequest request) {
        String roleCode = body.roleCode().trim().toUpperCase(Locale.ROOT);
        Role role = roleRepository.findByRoleCode(roleCode)
                .orElseThrow(() -> BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Vai trò không hợp lệ: " + roleCode));

        // Service-level enforcement of C3: unique ADMIN and unique SENIOR_STAFF
        if (role.isUniqueRole() && userRepository.existsByRole_RoleCode(roleCode)) {
            throw BusinessException.conflict(
                    ErrorCode.SINGLE_ROLE_VIOLATION,
                    "Hệ thống chỉ cho phép duy nhất 1 tài khoản mang vai trò " + role.getRoleName() + "."
            );
        }

        if (userRepository.existsByPhone(body.phone().trim())) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_RESOURCE, "Số điện thoại này đã được đăng ký.");
        }

        User user = User.create(
                role,
                body.name(),
                body.phone(),
                body.email(),
                passwordEncoder.encode(body.password()),
                clock.now()
        );
        user = userRepository.save(user);

        List<Long> assignedFarms = List.of();
        if (body.farmIds() != null && !body.farmIds().isEmpty()) {
            assignedFarms = employeeFarmPort.replaceFarmsForUser(user.getUserId(), body.farmIds());
        }

        Map<String, Object> snapshot = userAuditSnapshot(user);
        snapshot.put("farmIds", assignedFarms);
        auditService.log(admin.userId(), "CREATE_USER", "users", user.getUserId(), null, snapshot, request.getRemoteAddr());

        return new UserIdMessageResponse(user.getUserId(), "Đã tạo tài khoản thành công.");
    }

    @Transactional
    public UserSummaryResponse updateUser(
            UserPrincipal admin,
            Long id,
            UpdateUserRequest body,
            HttpServletRequest request
    ) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản #" + id));

        String roleCode = body.roleCode().trim().toUpperCase(Locale.ROOT);
        Role newRole = roleRepository.findByRoleCode(roleCode)
                .orElseThrow(() -> BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Vai trò không hợp lệ: " + roleCode));

        if (admin.userId().equals(id)) {
            if (!Boolean.TRUE.equals(body.active())) {
                throw BusinessException.badRequest(ErrorCode.BAD_REQUEST, "Không thể tự khóa tài khoản Quản trị đang đăng nhập.");
            }
            if (!newRole.isAdmin()) {
                throw BusinessException.badRequest(ErrorCode.BAD_REQUEST, "Không thể tự hạ quyền tài khoản Quản trị đang đăng nhập.");
            }
        }

        if (newRole.isUniqueRole() && userRepository.existsByRole_RoleCodeAndUserIdNot(roleCode, id)) {
            throw BusinessException.conflict(
                    ErrorCode.SINGLE_ROLE_VIOLATION,
                    "Hệ thống chỉ cho phép duy nhất 1 tài khoản mang vai trò " + newRole.getRoleName() + "."
            );
        }

        if (userRepository.existsByPhoneAndUserIdNot(body.phone().trim(), id)) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_RESOURCE, "Số điện thoại này đã thuộc về tài khoản khác.");
        }

        Map<String, Object> oldSnapshot = userAuditSnapshot(user);
        user.updateByAdmin(body.name(), body.phone(), body.email(), newRole, Boolean.TRUE.equals(body.active()), clock.now());
        user = userRepository.save(user);

        if (!user.isActive()) {
            refreshTokenRepository.revokeAllForUser(user.getUserId(), clock.now());
        }

        auditService.log(
                admin.userId(),
                "UPDATE_USER",
                "users",
                user.getUserId(),
                oldSnapshot,
                userAuditSnapshot(user),
                request.getRemoteAddr()
        );

        return toSummary(user, employeeFarmPort.listFarmIdsForUser(user.getUserId()));
    }

    @Transactional
    public UserToggleActiveResponse toggleActive(UserPrincipal admin, Long id, HttpServletRequest request) {
        if (admin.userId().equals(id)) {
            throw new IllegalArgumentException("Không thể tự khóa tài khoản Quản trị đang đăng nhập.");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản #" + id));
        boolean oldActive = user.isActive();
        boolean next = user.toggleActive(clock.now());
        userRepository.save(user);

        if (!next) {
            refreshTokenRepository.revokeAllForUser(user.getUserId(), clock.now());
        }

        auditService.log(
                admin.userId(),
                next ? "UNLOCK_USER" : "LOCK_USER",
                "users",
                id,
                Map.of("isActive", oldActive),
                Map.of("isActive", next),
                request.getRemoteAddr()
        );
        return new UserToggleActiveResponse(id, next, next ? "Đã mở khóa tài khoản." : "Đã tạm khóa tài khoản.");
    }

    @Transactional
    public ResetPasswordResponse resetPassword(UserPrincipal admin, Long id, HttpServletRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản #" + id));
        String temporaryPassword = generateTemporaryPassword();
        user.changePasswordHash(passwordEncoder.encode(temporaryPassword), clock.now());
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(user.getUserId(), clock.now());
        auditService.log(admin.userId(), "RESET_PASSWORD", "users", id, request.getRemoteAddr());
        return new ResetPasswordResponse(
                id,
                temporaryPassword,
                "Đã đặt mật khẩu tạm. Yêu cầu người dùng đổi mật khẩu sau khi đăng nhập."
        );
    }

    private static String generateTemporaryPassword() {
        final String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(14);
        for (int i = 0; i < 14; i++) {
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    @Transactional
    public AssignFarmsResponse assignFarms(
            UserPrincipal admin,
            Long userId,
            AssignFarmsRequest body,
            HttpServletRequest request
    ) {
        if (!userRepository.existsById(userId)) {
            throw BusinessException.notFound("Không tìm thấy tài khoản #" + userId);
        }
        List<Long> oldFarms = employeeFarmPort.listFarmIdsForUser(userId);
        List<Long> newFarms = employeeFarmPort.replaceFarmsForUser(userId, body.farmIds());
        auditService.log(
                admin.userId(),
                "ASSIGN_EMPLOYEE_FARMS",
                "employee_farms",
                userId,
                Map.of("farmIds", oldFarms),
                Map.of("farmIds", newFarms),
                request.getRemoteAddr()
        );
        return new AssignFarmsResponse(userId, newFarms, "Đã cập nhật phân công trang trại thành công.");
    }

    private static Map<String, Object> userAuditSnapshot(User u) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fullName", u.getFullName());
        map.put("phone", u.getPhone());
        map.put("email", u.getEmail());
        map.put("roleCode", u.getRole().getRoleCode());
        map.put("isActive", u.isActive());
        return map;
    }

    private static UserSummaryResponse toSummary(User u, List<Long> farmIds) {
        return new UserSummaryResponse(
                u.getUserId(),
                u.getFullName(),
                u.getPhone(),
                u.getEmail(),
                u.isActive(),
                u.isMfaEnabled(),
                u.getFailedLoginAttempts(),
                u.getLockedUntil(),
                u.getLastLoginAt(),
                u.getCreatedAt(),
                u.getRole().getRoleId(),
                u.getRole().getRoleCode(),
                u.getRole().getRoleName(),
                farmIds
        );
    }
}
