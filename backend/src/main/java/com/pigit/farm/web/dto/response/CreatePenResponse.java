package com.pigit.farm.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả thêm mới ô chuồng")
public record CreatePenResponse(
        @Schema(description = "ID ô chuồng vừa tạo", example = "12")
        Long penId,

        @Schema(description = "Thông báo kết quả", example = "Đã thêm ô chuồng Chuồng A5 thành công.")
        String message
) {
}
