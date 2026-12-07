package com.farm.management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter 
@Setter 
public class UpdateProfileRequest {
    @NotBlank(message = "Tên không được để trống")
    @Schema(description = "Tên tài khoản", example = "Nguyen Van A")
    private String name;

    @Email(message = "Email không đúng định dạng.")
    @Schema(description = "Email liên hệ (có thể để trống)", example = "admin@pigit.vn")
    private String email;
}
