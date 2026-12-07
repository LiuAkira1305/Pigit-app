package com.farm.management.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Builder 
@Setter 
@AllArgsConstructor 
@NoArgsConstructor 
public class LoginResponse {
    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String token;

    @Schema(description = "Thông tin hồ sơ người dùng đang đăng nhập")
    private UserProfileResponse user;
}
