package com.pigit.shared.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thao tác thành công trả về mã đối tượng và thông báo.")
public record IdMessageResponse(
        @Schema(description = "Mã đối tượng vừa tạo hoặc cập nhật.") Long id,
        String message
) {
}