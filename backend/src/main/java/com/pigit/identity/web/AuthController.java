package com.pigit.identity.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.application.AuthService;
import com.pigit.identity.web.dto.request.ChangePasswordRequest;
import com.pigit.identity.web.dto.request.LoginRequest;
import com.pigit.identity.web.dto.request.UpdateProfileRequest;
import com.pigit.identity.web.dto.response.HealthResponse;
import com.pigit.identity.web.dto.response.LoginResponse;
import com.pigit.identity.web.dto.response.MessageResponse;
import com.pigit.identity.web.dto.response.UpdateProfileResponse;
import com.pigit.identity.web.dto.response.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Authentication", description = "Xác thực, phiên đăng nhập và hồ sơ cá nhân")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/health")
    @Operation(summary = "Kiểm tra trạng thái hệ thống và kết nối CSDL")
    public HealthResponse health() {
        return authService.health();
    }

    @PostMapping("/auth/login")
    @Operation(
            summary = "Đăng nhập bằng số điện thoại/email và mật khẩu",
            responses = @ApiResponse(
                    responseCode = "200",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))
            )
    )
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return authService.login(body, request, response);
    }

    @PostMapping("/auth/logout")
    @Operation(summary = "Đăng xuất và xóa cookie phiên đăng nhập")
    public ResponseEntity<MessageResponse> logout(HttpServletResponse response) {
        return ResponseEntity.ok(authService.logout(response));
    }

    @GetMapping("/auth/me")
    @Operation(summary = "Lấy thông tin hồ sơ người dùng hiện tại")
    public UserProfileResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.me(principal);
    }

    @PutMapping("/auth/profile")
    @Operation(summary = "Cập nhật họ tên và email cá nhân")
    public UpdateProfileResponse updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest body
    ) {
        return authService.updateProfile(principal, body);
    }

    @PutMapping("/auth/password")
    @Operation(summary = "Đổi mật khẩu tài khoản hiện tại")
    public MessageResponse changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest body,
            HttpServletRequest request
    ) {
        return authService.changePassword(principal, body, request);
    }
}