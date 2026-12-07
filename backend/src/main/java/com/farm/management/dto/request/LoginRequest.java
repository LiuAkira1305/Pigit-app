package com.farm.management.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequest {
    @Schema(description = "Số điện thoại, email hoặc 'admin'", example = "0905214387")
    private String identifier;

    @Schema(description = "Email đăng nhập (fallback nếu không truyền identifier)", hidden = true)
    private String email;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Schema(description = "Mật khẩu người dùng", example = "Password123!")
    private String password;

    @JsonIgnore
    @AssertTrue(message = "Vui lòng nhập số điện thoại hoặc email.")
    public boolean isIdentifierProvided() {
        return !resolveIdentifier().isEmpty();
    }

    public String resolveIdentifier() {
        if (identifier != null && !identifier.isBlank()) {
            return identifier.trim();
        }
        if (email != null && !email.isBlank()) {
            return email.trim();
        }
        return "";
    }
}
