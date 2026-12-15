package com.pigit.identity.application;

import com.pigit.identity.domain.RefreshToken;
import com.pigit.identity.domain.User;
import com.pigit.identity.infrastructure.JwtAuthFilter;
import com.pigit.identity.infrastructure.RefreshTokenRepository;
import com.pigit.identity.infrastructure.SecurityAuditService;
import com.pigit.identity.infrastructure.SecurityProperties;
import com.pigit.identity.infrastructure.UserRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class RefreshTokenService {

    public static final String REFRESH_COOKIE_NAME = "pigit_refresh_token";
    private static final String REFRESH_COOKIE_PATH = "/api/auth";
    private static final String SSE_TICKET_COOKIE_PATH = "/api/notifications";

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final SecurityAuditService auditService;
    private final SecurityProperties securityProperties;
    private final BusinessClock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            SecurityAuditService auditService,
            SecurityProperties securityProperties,
            BusinessClock clock
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.securityProperties = securityProperties;
        this.clock = clock;
    }

    @Transactional
    public void issueNewFamily(User user, HttpServletRequest request, HttpServletResponse response) {
        String familyId = UUID.randomUUID().toString();
        String rawToken = generateRawToken();
        String hash = sha256Hex(rawToken);
        Instant now = clock.now();
        Instant expiresAt = now.plus(securityProperties.refreshTokenExpirationDays(), ChronoUnit.DAYS);

        RefreshToken entity = RefreshToken.issue(
                user.getUserId(),
                familyId,
                hash,
                expiresAt,
                request.getRemoteAddr(),
                request.getHeader("User-Agent"),
                now
        );
        refreshTokenRepository.save(entity);
        setRefreshCookie(response, rawToken);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public User rotate(HttpServletRequest request, HttpServletResponse response) {
        String rawToken = extractRefreshCookie(request);
        if (rawToken == null || rawToken.isBlank()) {
            clearCookies(response);
            throw new BusinessException(
                    ErrorCode.INVALID_REFRESH_TOKEN,
                    HttpStatus.UNAUTHORIZED,
                    "Phiên đăng nhập không hợp lệ hoặc đã hết hạn."
            );
        }

        String hash = sha256Hex(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash).orElse(null);
        if (existing == null) {
            clearCookies(response);
            throw new BusinessException(
                    ErrorCode.INVALID_REFRESH_TOKEN,
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token không hợp lệ."
            );
        }

        Instant now = clock.now();
        if (existing.isRevoked()) {
            // Token reuse detected -> revoke entire family immediately!
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            auditService.log(
                    existing.getUserId(),
                    "REFRESH_TOKEN_REUSE_DETECTED",
                    "refresh_tokens",
                    existing.getTokenId(),
                    null,
                    Map.of("familyId", existing.getFamilyId()),
                    request.getRemoteAddr()
            );
            clearCookies(response);
            throw new BusinessException(
                    ErrorCode.INVALID_REFRESH_TOKEN,
                    HttpStatus.UNAUTHORIZED,
                    "Phát hiện sử dụng lại refresh token. Toàn bộ phiên đã bị thu hồi, vui lòng đăng nhập lại."
            );
        }

        if (existing.isExpiredAt(now)) {
            existing.revoke(now);
            refreshTokenRepository.save(existing);
            clearCookies(response);
            throw new BusinessException(
                    ErrorCode.INVALID_REFRESH_TOKEN,
                    HttpStatus.UNAUTHORIZED,
                    "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            );
        }

        User user = userRepository.findById(existing.getUserId()).orElse(null);
        if (user == null || !user.isActive() || user.isLockedAt(now)) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            clearCookies(response);
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED,
                    HttpStatus.UNAUTHORIZED,
                    "Tài khoản không khả dụng hoặc đang bị khóa."
            );
        }

        String nextRaw = generateRawToken();
        String nextHash = sha256Hex(nextRaw);
        existing.rotateTo(nextHash, now);
        refreshTokenRepository.save(existing);

        RefreshToken replacement = RefreshToken.issue(
                user.getUserId(),
                existing.getFamilyId(),
                nextHash,
                now.plus(securityProperties.refreshTokenExpirationDays(), ChronoUnit.DAYS),
                request.getRemoteAddr(),
                request.getHeader("User-Agent"),
                now
        );
        refreshTokenRepository.save(replacement);
        setRefreshCookie(response, nextRaw);
        return user;
    }

    @Transactional
    public void revokeFromCookie(HttpServletRequest request, HttpServletResponse response) {
        String rawToken = extractRefreshCookie(request);
        if (rawToken != null && !rawToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(sha256Hex(rawToken))
                    .ifPresent(rt -> refreshTokenRepository.revokeFamily(rt.getFamilyId(), clock.now()));
        }
        clearCookies(response);
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        refreshTokenRepository.revokeAllForUser(userId, clock.now());
    }

    private void setRefreshCookie(HttpServletResponse response, String rawToken) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, rawToken)
                .httpOnly(true)
                .secure(securityProperties.cookieSecure())
                .sameSite("Strict")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(Duration.ofDays(securityProperties.refreshTokenExpirationDays()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * HttpOnly SSE stream ticket — Path limited to notifications; EventSource sends it with credentials.
     */
    public void setSseStreamTicketCookie(HttpServletResponse response, String ticket, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(JwtAuthFilter.SSE_TICKET_COOKIE, ticket)
                .httpOnly(true)
                .secure(securityProperties.cookieSecure())
                .sameSite("Lax")
                .path(SSE_TICKET_COOKIE_PATH)
                .maxAge(Duration.ofSeconds(Math.max(1, maxAgeSeconds)))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearCookies(HttpServletResponse response) {
        ResponseCookie clearRefresh = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(securityProperties.cookieSecure())
                .sameSite("Strict")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
        ResponseCookie clearLegacy = ResponseCookie.from("pigit_token", "")
                .httpOnly(true)
                .secure(securityProperties.cookieSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        ResponseCookie clearSse = ResponseCookie.from(JwtAuthFilter.SSE_TICKET_COOKIE, "")
                .httpOnly(true)
                .secure(securityProperties.cookieSecure())
                .sameSite("Lax")
                .path(SSE_TICKET_COOKIE_PATH)
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, clearRefresh.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, clearLegacy.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, clearSse.toString());
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
