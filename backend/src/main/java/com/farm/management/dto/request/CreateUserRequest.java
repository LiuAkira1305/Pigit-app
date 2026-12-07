package com.farm.management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.*;

@Getter 
@Setter 
public class CreateUserRequest {
    @NotBlank(message = "Họ và tên không được để trống.")
    @Schema(description = "Họ và tên người dùng", example = "Nguyễn Văn A")
    private String name;

    @NotBlank(message = "Số điện thoại không được để trống.")
    @Schema(description = "Số điện thoại của người dùng", example = "0905055928")
    private String phone;

    @Email(message = "Email không đúng định dạng.")
    @Schema(description = "Email của người dùng", example = "admin@pigit.vn")
    private String email;

    @Schema(description = "Mã vai trò của người dùng trong công ty", example = "COMPANY_STAFF")
    private String roleCode;

    @Schema(description = "Mật khẩu của người dùng (ít nhất 6 ký tự)", example = "Password123!")
    @Size(min = 6, message = "Mật khẩu ít nhất 6 ký tự.")
    private String password;
}
