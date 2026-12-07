package com.pigit.identity.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequest {

    @NotBlank(message = "Mật khẩu hiện tại không được để trống.")
    @Schema(description = "Mật khẩu hiện tại", example = "admin123")
    private String currentPassword;

    @NotBlank(message = "Mật khẩu mới không được để trống.")
    @Size(min = 6, max = 100, message = "Mật khẩu mới phải có ít nhất 6 ký tự.")
    @Schema(description = "Mật khẩu mới (tối thiểu 6 ký tự)", example = "newpass123")
    private String newPassword;
}
