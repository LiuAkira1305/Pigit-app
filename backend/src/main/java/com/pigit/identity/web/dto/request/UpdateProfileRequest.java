package com.pigit.identity.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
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
public class UpdateProfileRequest {

    @NotBlank(message = "Họ tên không được để trống.")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
    @Schema(description = "Họ và tên người dùng", example = "Nguyễn Văn Phúc")
    private String name;

    @Email(message = "Email không đúng định dạng.")
    @Size(max = 150, message = "Email tối đa 150 ký tự.")
    @Schema(description = "Email liên hệ", example = "admin@pigit.vn")
    private String email;
}
