package com.pigit.identity.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            String identifier,
            String email,
            @NotBlank(message = "Mật khẩu không được để trống.")
            String password
    ) {
        public String resolvedIdentifier() {
            if (identifier != null && !identifier.isBlank()) {
                return identifier.trim();
            }
            return email != null ? email.trim() : "";
        }
    }

    public record MfaVerifyRequest(
            @NotBlank(message = "Thiếu mã phiên xác thực MFA.")
            String mfaToken,
            @NotBlank(message = "Vui lòng nhập mã OTP 6 chữ số.")
            @Pattern(regexp = "\\d{6}", message = "Mã OTP phải gồm đúng 6 chữ số.")
            String code
    ) {
    }

    public record MfaConfirmRequest(
            @NotBlank(message = "Vui lòng nhập mã OTP 6 chữ số.")
            @Pattern(regexp = "\\d{6}", message = "Mã OTP phải gồm đúng 6 chữ số.")
            String code
    ) {
    }

    public record MfaSetupResponse(
            String otpAuthUri,
            String manualSecret,
            String message
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Họ tên không được để trống.")
            @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
            String name,
            @Size(max = 120, message = "Email tối đa 120 ký tự.")
            String email
    ) {
    }

    public record HealthResponse(String status, String database) {
    }

    public record MfaEnabledMessageResponse(boolean mfaEnabled, String message) {
    }

    public record UpdateProfileResponse(String message, String name, String email) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Vui lòng nhập mật khẩu hiện tại.")
            String currentPassword,
            @NotBlank(message = "Vui lòng nhập mật khẩu mới.")
            @Size(min = 6, max = 100, message = "Mật khẩu mới phải từ 6 đến 100 ký tự.")
            String newPassword
    ) {
    }

    public record SseStreamTicketResponse(long expiresInSeconds, String message) {
    }

    public record AuthUserResponse(
            Long userId,
            String id,
            String name,
            String phone,
            String email,
            String roleCode,
            String role,
            boolean mfaEnabled,
            String avatarText,
            String defaultRoute
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LoginResponse(
            String token,
            Long expiresInSeconds,
            boolean mfaRequired,
            Boolean mfaSetupRequired,
            String mfaToken,
            String otpAuthUri,
            String manualSecret,
            AuthUserResponse user,
            String message
    ) {
        public static LoginResponse authenticated(String token, long expiresInSeconds, AuthUserResponse user) {
            return new LoginResponse(token, expiresInSeconds, false, null, null, null, null, user, null);
        }

        public static LoginResponse mfaChallenge(String mfaToken) {
            return new LoginResponse(
                    null, null, true, false, mfaToken, null, null, null,
                    "Vui lòng nhập mã OTP 6 chữ số từ ứng dụng xác thực."
            );
        }

        public static LoginResponse mfaSetupChallenge(String mfaToken, String otpAuthUri, String manualSecret) {
            return new LoginResponse(
                    null, null, true, true, mfaToken, otpAuthUri, manualSecret, null,
                    "Tài khoản Admin bắt buộc kích hoạt xác thực 2 lớp (TOTP) trước khi đăng nhập."
            );
        }
    }
}
