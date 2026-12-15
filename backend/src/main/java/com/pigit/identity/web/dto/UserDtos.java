package com.pigit.identity.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class UserDtos {

    private UserDtos() {
    }

    public record CreateUserRequest(
            @NotBlank(message = "Họ tên không được để trống.")
            @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
            String name,
            @NotBlank(message = "Số điện thoại không được để trống.")
            @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự.")
            String phone,
            @Size(max = 120, message = "Email tối đa 120 ký tự.")
            String email,
            @NotBlank(message = "Vai trò không được để trống.")
            String roleCode,
            @NotBlank(message = "Mật khẩu không được để trống.")
            @Size(min = 8, max = 100, message = "Mật khẩu phải từ 8 đến 100 ký tự.")
            String password,
            List<Long> farmIds
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank(message = "Họ tên không được để trống.")
            @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
            String name,
            @NotBlank(message = "Số điện thoại không được để trống.")
            @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự.")
            String phone,
            @Size(max = 120, message = "Email tối đa 120 ký tự.")
            String email,
            @NotBlank(message = "Vai trò không được để trống.")
            String roleCode,
            @NotNull(message = "Trạng thái hoạt động không được để trống.")
            Boolean active
    ) {
    }

    public record AssignFarmsRequest(
            @NotNull(message = "Danh sách trang trại không được để trống.")
            List<Long> farmIds
    ) {
    }

    public record UserSummaryResponse(
            Long userId,
            String fullName,
            String phone,
            String email,
            boolean active,
            boolean mfaEnabled,
            int failedLoginAttempts,
            Instant lockedUntil,
            Instant lastLoginAt,
            Instant createdAt,
            Short roleId,
            String roleCode,
            String roleName,
            List<Long> farmIds
    ) {
    }

    public record UserIdMessageResponse(Long userId, String message) {
    }

    public record ResetPasswordResponse(Long userId, String temporaryPassword, String message) {
    }

    public record UserToggleActiveResponse(Long userId, boolean isActive, String message) {
    }

    public record AssignFarmsResponse(Long userId, List<Long> farmIds, String message) {
    }
}
