package com.pigit.identity.application;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.domain.User;
import com.pigit.identity.infrastructure.*;
import com.pigit.identity.web.dto.AuthDtos.*;
import com.pigit.shared.web.dto.MessageResponse;
import com.pigit.shared.config.BusinessProperties;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final JdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final TotpService totpService;
    private final AesGcmCryptoService cryptoService;
    private final SecurityAuditService auditService;
    private final BusinessProperties businessProperties;
    private final BusinessClock clock;

    public AuthService(
            JdbcTemplate jdbc,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            TotpService totpService,
            AesGcmCryptoService cryptoService,
            SecurityAuditService auditService,
            BusinessProperties businessProperties,
            BusinessClock clock
    ) {
        this.jdbc = jdbc;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.totpService = totpService;
        this.cryptoService = cryptoService;
        this.auditService = auditService;
        this.businessProperties = businessProperties;
        this.clock = clock;
    }

    public HealthResponse health() {
        Integer ok = jdbc.queryForObject("SELECT 1", Integer.class);
        return new HealthResponse("UP", ok != null && ok == 1 ? "CONNECTED" : "DOWN");
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse login(
            LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String identifier = body.resolvedIdentifier();
        if (identifier.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập số điện thoại hoặc email.");
        }

        String normalized = "admin".equalsIgnoreCase(identifier) ? "admin@pigit.vn" : identifier;
        String ip = request.getRemoteAddr();
        Instant now = clock.now();

        User user = userRepository.findByPhoneOrEmailIgnoreCase(normalized).orElse(null);
        if (user == null) {
            auditService.log(null, "LOGIN_FAILED", "users", null, null, Map.of("identifier", identifier), ip);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Tài khoản hoặc mật khẩu không đúng.");
        }

        if (!user.isActive()) {
            auditService.log(user.getUserId(), "LOGIN_BLOCKED_INACTIVE", "users", user.getUserId(), ip);
            throw BusinessException.forbidden("Tài khoản đang bị tạm khóa. Vui lòng liên hệ chủ đại lý.");
        }

        int maxAttempts = businessProperties.auth().maxFailedLoginAttempts();
        int lockMinutes = businessProperties.auth().lockDurationMinutes();

        if (user.isLockedAt(now)) {
            auditService.log(user.getUserId(), "LOGIN_BLOCKED_LOCKED", "users", user.getUserId(), ip);
            throw new BusinessException(
                    ErrorCode.ACCOUNT_LOCKED,
                    HttpStatus.LOCKED,
                    "Tài khoản tạm khóa " + lockMinutes + " phút do nhập sai mật khẩu quá " + maxAttempts + " lần. Vui lòng thử lại sau."
            );
        }

        if (!passwordEncoder.matches(body.password(), user.getPasswordHash())) {
            int attempts = user.recordFailedLogin(maxAttempts, lockMinutes, now);
            userRepository.save(user);
            auditService.log(
                    user.getUserId(),
                    "LOGIN_FAILED",
                    "users",
                    user.getUserId(),
                    null,
                    Map.of("failedAttempts", attempts),
                    ip
            );
            int remaining = Math.max(0, maxAttempts - attempts);
            String msg = remaining == 0
                    ? "Sai mật khẩu " + maxAttempts + " lần liên tiếp. Tài khoản đã bị tạm khóa " + lockMinutes + " phút."
                    : "Mật khẩu chưa đúng. Bạn còn " + remaining + " lần thử.";
            throw new BusinessException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, msg);
        }

        // Constraint C7: Admin account MUST authenticate with TOTP MFA
        if (user.getRole().isAdmin()) {
            String mfaToken = jwtService.generateMfaChallengeToken(user.getUserId());
            if (!user.isMfaEnabled()) {
                String secret;
                if (user.getMfaSecretEnc() != null && user.getMfaSecretEnc().length > 0) {
                    secret = cryptoService.decrypt(user.getMfaSecretEnc());
                } else {
                    secret = totpService.generateSecret();
                    user.stageMfaSecret(cryptoService.encrypt(secret), now);
                    userRepository.save(user);
                }
                String label = user.getEmail() != null ? user.getEmail() : user.getPhone();
                String otpAuthUri = totpService.buildOtpAuthUri(label, secret);
                auditService.log(user.getUserId(), "ADMIN_MFA_SETUP_CHALLENGE", "users", user.getUserId(), ip);
                return LoginResponse.mfaSetupChallenge(mfaToken, otpAuthUri, secret);
            }
            auditService.log(user.getUserId(), "ADMIN_MFA_CHALLENGE", "users", user.getUserId(), ip);
            return LoginResponse.mfaChallenge(mfaToken);
        }

        return completeAuthenticatedLogin(user, request, response, now);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse verifyMfaLogin(
            MfaVerifyRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        Claims claims;
        try {
            claims = jwtService.parseClaims(body.mfaToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Phiên xác thực MFA đã hết hạn hoặc không hợp lệ.");
        }

        if (!jwtService.isMfaChallengeToken(claims)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Token không hợp lệ cho bước xác thực MFA.");
        }

        Long userId = Long.valueOf(claims.getSubject());
        Instant now = clock.now();
        String ip = request.getRemoteAddr();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại."));

        if (!user.isActive() || user.isLockedAt(now)) {
            throw BusinessException.forbidden("Tài khoản đang bị khóa hoặc ngừng hoạt động.");
        }

        if (user.getMfaSecretEnc() == null || user.getMfaSecretEnc().length == 0) {
            throw new BusinessException(ErrorCode.MFA_REQUIRED, HttpStatus.BAD_REQUEST, "Tài khoản chưa được thiết lập khóa MFA.");
        }

        String secret = cryptoService.decrypt(user.getMfaSecretEnc());
        if (!totpService.verifyCode(secret, body.code(), now)) {
            auditService.log(user.getUserId(), "MFA_VERIFY_FAILED", "users", user.getUserId(), ip);
            throw new BusinessException(ErrorCode.INVALID_MFA_CODE, HttpStatus.UNAUTHORIZED, "Mã OTP không chính xác hoặc đã hết hạn.");
        }

        if (!user.isMfaEnabled()) {
            user.confirmStagedMfa(now);
            auditService.log(
                    user.getUserId(),
                    "MFA_ENABLED",
                    "users",
                    user.getUserId(),
                    Map.of("mfaEnabled", false),
                    Map.of("mfaEnabled", true),
                    ip
            );
        }

        return completeAuthenticatedLogin(user, request, response, now);
    }

    @Transactional
    public MfaSetupResponse setupMfa(UserPrincipal principal, HttpServletRequest request) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản."));
        String secret = totpService.generateSecret();
        user.stageMfaSecret(cryptoService.encrypt(secret), clock.now());
        userRepository.save(user);

        String label = user.getEmail() != null ? user.getEmail() : user.getPhone();
        String otpAuthUri = totpService.buildOtpAuthUri(label, secret);
        auditService.log(user.getUserId(), "MFA_SETUP_INITIATED", "users", user.getUserId(), request.getRemoteAddr());
        return new MfaSetupResponse(
                otpAuthUri,
                secret,
                "Quét mã QR bằng Google Authenticator/Authy và nhập mã 6 chữ số để xác nhận."
        );
    }

    @Transactional
    public MfaEnabledMessageResponse confirmMfa(UserPrincipal principal, MfaConfirmRequest body, HttpServletRequest request) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản."));
        if (user.getMfaSecretEnc() == null || user.getMfaSecretEnc().length == 0) {
            throw BusinessException.badRequest(ErrorCode.BAD_REQUEST, "Vui lòng khởi tạo MFA trước khi xác nhận.");
        }
        String secret = cryptoService.decrypt(user.getMfaSecretEnc());
        Instant now = clock.now();
        if (!totpService.verifyCode(secret, body.code(), now)) {
            throw new BusinessException(ErrorCode.INVALID_MFA_CODE, HttpStatus.BAD_REQUEST, "Mã OTP không đúng.");
        }
        boolean previouslyEnabled = user.isMfaEnabled();
        user.confirmStagedMfa(now);
        userRepository.save(user);
        auditService.log(
                user.getUserId(),
                "MFA_CONFIRMED",
                "users",
                user.getUserId(),
                Map.of("mfaEnabled", previouslyEnabled),
                Map.of("mfaEnabled", true),
                request.getRemoteAddr()
        );
        return new MfaEnabledMessageResponse(true, "Đã kích hoạt xác thực 2 lớp (TOTP) thành công.");
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        User user = refreshTokenService.rotate(request, response);
        String accessToken = jwtService.generateAccessToken(user.toPrincipal());
        return LoginResponse.authenticated(accessToken, jwtService.getAccessExpirationSeconds(), toAuthUserResponse(user));
    }

    @Transactional
    public MessageResponse logout(HttpServletRequest request, HttpServletResponse response) {
        refreshTokenService.revokeFromCookie(request, response);
        return new MessageResponse("Đã đăng xuất.");
    }

    /**
     * Issues a short-lived SSE stream ticket as HttpOnly cookie (for EventSource).
     * Call with Bearer access token, then open GET /api/notifications/stream with credentials.
     */
    public SseStreamTicketResponse issueSseStreamTicket(UserPrincipal principal, HttpServletResponse response) {
        String ticket = jwtService.generateSseStreamTicket(principal.userId());
        long expiresIn = jwtService.getSseStreamTicketExpirationSeconds();
        refreshTokenService.setSseStreamTicketCookie(response, ticket, expiresIn);
        return new SseStreamTicketResponse(
                expiresIn,
                "Đã cấp ticket SSE. Mở EventSource tới /api/notifications/stream với credentials (không đưa JWT lên query)."
        );
    }

    public AuthUserResponse me(UserPrincipal principal) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản."));
        return toAuthUserResponse(user);
    }

    @Transactional
    public UpdateProfileResponse updateProfile(
            UserPrincipal principal,
            UpdateProfileRequest body,
            HttpServletRequest request
    ) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản."));
        Map<String, Object> oldValues = profileSnapshot(user);
        user.updateProfile(body.name(), body.email(), clock.now());
        userRepository.save(user);
        auditService.log(
                user.getUserId(),
                "UPDATE_PROFILE",
                "users",
                user.getUserId(),
                oldValues,
                profileSnapshot(user),
                request.getRemoteAddr()
        );
        return new UpdateProfileResponse(
                "Đã cập nhật hồ sơ thành công.",
                user.getFullName(),
                user.getEmail() != null ? user.getEmail() : ""
        );
    }

    @Transactional
    public MessageResponse changePassword(
            UserPrincipal principal,
            ChangePasswordRequest body,
            HttpServletRequest request
    ) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản."));
        if (!passwordEncoder.matches(body.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        }
        user.changePasswordHash(passwordEncoder.encode(body.newPassword()), clock.now());
        userRepository.save(user);
        refreshTokenService.revokeAllForUser(user.getUserId());
        auditService.log(user.getUserId(), "PASSWORD_CHANGED", "users", user.getUserId(), request.getRemoteAddr());
        return new MessageResponse("Đã đổi mật khẩu thành công.");
    }

    private LoginResponse completeAuthenticatedLogin(
            User user,
            HttpServletRequest request,
            HttpServletResponse response,
            Instant now
    ) {
        user.recordSuccessfulLogin(now);
        userRepository.save(user);
        auditService.log(user.getUserId(), "LOGIN_SUCCESS", "users", user.getUserId(), request.getRemoteAddr());

        String accessToken = jwtService.generateAccessToken(user.toPrincipal());
        refreshTokenService.issueNewFamily(user, request, response);
        return LoginResponse.authenticated(accessToken, jwtService.getAccessExpirationSeconds(), toAuthUserResponse(user));
    }

    private static Map<String, Object> profileSnapshot(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fullName", user.getFullName());
        map.put("email", user.getEmail());
        return map;
    }

    private static AuthUserResponse toAuthUserResponse(User user) {
        String name = user.getFullName();
        String roleCode = user.getRole().getRoleCode();
        return new AuthUserResponse(
                user.getUserId(),
                "PIGIT-" + String.format("%03d", user.getUserId()),
                name,
                user.getPhone(),
                user.getEmail() != null ? user.getEmail() : "",
                roleCode,
                user.getRole().getRoleName(),
                user.isMfaEnabled(),
                name.isEmpty() ? "P" : name.substring(0, 1).toUpperCase(),
                defaultRouteForRole(roleCode)
        );
    }

    private static String defaultRouteForRole(String roleCode) {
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
