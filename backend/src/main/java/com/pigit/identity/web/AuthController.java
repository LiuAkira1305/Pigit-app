package com.pigit.identity.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.application.AuthService;
import com.pigit.identity.web.dto.AuthDtos.*;
import com.pigit.shared.web.dto.MessageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth", description = "Đăng nhập, phiên làm việc và hồ sơ.")
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return authService.health();
    }

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(authService.login(body, request, response));
    }

    @PostMapping("/auth/mfa/verify")
    public ResponseEntity<LoginResponse> verifyMfa(
            @Valid @RequestBody MfaVerifyRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(authService.verifyMfaLogin(body, request, response));
    }

    @PostMapping("/auth/mfa/setup")
    @PreAuthorize("hasRole('ADMIN')")
    public MfaSetupResponse setupMfa(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request
    ) {
        return authService.setupMfa(principal, request);
    }

    @PostMapping("/auth/mfa/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public MfaEnabledMessageResponse confirmMfa(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody MfaConfirmRequest body,
            HttpServletRequest request
    ) {
        return authService.confirmMfa(principal, body, request);
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<LoginResponse> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(authService.refresh(request, response));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<MessageResponse> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ResponseEntity.ok(authService.logout(request, response));
    }

    /**
     * Mint short-lived HttpOnly cookie for SSE EventSource (no JWT in query string).
     */
    @PostMapping("/auth/sse-stream-ticket")
    public SseStreamTicketResponse issueSseStreamTicket(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletResponse response
    ) {
        return authService.issueSseStreamTicket(principal, response);
    }

    @GetMapping("/auth/me")
    public AuthUserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.me(principal);
    }

    @PutMapping("/auth/profile")
    public UpdateProfileResponse updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest body,
            HttpServletRequest request
    ) {
        return authService.updateProfile(principal, body, request);
    }

    @PutMapping("/auth/password")
    public MessageResponse changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest body,
            HttpServletRequest request
    ) {
        return authService.changePassword(principal, body, request);
    }
}