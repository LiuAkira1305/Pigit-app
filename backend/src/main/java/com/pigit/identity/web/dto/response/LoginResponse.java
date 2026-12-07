package com.pigit.identity.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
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
public class LoginResponse {

    @Schema(description = "JWT access token")
    private String token;

    @Schema(description = "Thông tin hồ sơ người dùng đã đăng nhập")
    private UserProfileResponse user;
}
