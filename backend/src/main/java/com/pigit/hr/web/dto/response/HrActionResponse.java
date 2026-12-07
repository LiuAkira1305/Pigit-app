package com.pigit.hr.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả thao tác nghiệp vụ nhân sự")
public record HrActionResponse(
        @Schema(description = "Thông báo kết quả", example = "Đã lưu chấm công hôm nay thành công!")
        String message
) {
}
