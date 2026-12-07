package com.farm.management.controller;

import com.farm.management.dto.request.ChangePasswordRequest;
import com.farm.management.dto.request.LoginRequest;
import com.farm.management.dto.request.UpdateProfileRequest;
import com.farm.management.dto.response.LoginResponse;
import com.farm.management.dto.response.MessageResponse;
import com.farm.management.dto.response.UpdateProfileResponse;
import com.farm.management.dto.response.UserProfileResponse;
import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Quản lý đăng nhập, đăng xuất, hồ sơ cá nhân và đổi mật khẩu")
public class AuthController {

    private static final String TOKEN_COOKIE_NAME = "pigit_token";

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập hệ thống", description = "Đăng nhập bằng số điện thoại hoặc email và mật khẩu để nhận JWT token")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        LoginResponse result = authService.login(request, httpRequest.getRemoteAddr());

        ResponseCookie cookie = ResponseCookie.from(TOKEN_COOKIE_NAME, result.getToken())
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofHours(24))
                .build();
        httpResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất hệ thống", description = "Xóa cookie phiên đăng nhập pigit_token")
    public ResponseEntity<MessageResponse> logout(HttpServletResponse httpResponse) {
        ResponseCookie clear = ResponseCookie.from(TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        httpResponse.addHeader(HttpHeaders.SET_COOKIE, clear.toString());

        return ResponseEntity.ok(MessageResponse.builder()
                .message("Đã đăng xuất.")
                .build());
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản đang đăng nhập", description = "Cần truyền kèm Bearer JWT Token ở Header hoặc cookie phiên")
    public UserProfileResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.me(principal);
    }

    @PutMapping("/profile")
    @Operation(summary = "Cập nhật hồ sơ cá nhân", description = "Cập nhật họ tên và email của người dùng đang đăng nhập")
    public UpdateProfileResponse updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(principal, request);
    }

    @PutMapping("/password")
    @Operation(summary = "Đổi mật khẩu", description = "Đổi mật khẩu cho người dùng đang đăng nhập")
    public MessageResponse changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        return authService.changePassword(principal, request, httpRequest.getRemoteAddr());
    }
}
