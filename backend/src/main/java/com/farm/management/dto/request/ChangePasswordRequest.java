package com.farm.management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter 
@Setter
public class ChangePasswordRequest {
    @NotBlank(message = "Mật khẩu hiện tại không được để trống")
    @Schema(description = "Mật khẩu hiện tại", example = "Password123!")
    private String currentPassword;

    @NotBlank(message = "Mật khẩu mới không được để trống")
    @Schema(description = "Mật khẩu mới (ít nhất 6 ký tự)", example = "Password12345!")
    @Size(min = 6, message = "Mật khẩu mới phải có ít nhất 6 ký tự.")
    private String newPassword;
}
