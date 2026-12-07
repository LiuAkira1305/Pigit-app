package com.pigit.identity.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateProfileResponse(
        @Schema(description = "Thông báo kết quả", example = "Đã cập nhật hồ sơ thành công.")
        String message,
        @Schema(description = "Họ tên sau cập nhật", example = "Nguyễn Văn Phúc")
        String name,
        @Schema(description = "Email sau cập nhật", example = "admin@pigit.vn")
        String email
) {
}
