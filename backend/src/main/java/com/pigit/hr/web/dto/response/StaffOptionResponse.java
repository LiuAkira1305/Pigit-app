package com.pigit.hr.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lựa chọn nhân viên cho biểu mẫu chấm công")
public record StaffOptionResponse(
        @JsonProperty("user_id")
        @Schema(description = "ID nhân viên", example = "3")
        Long userId,

        @JsonProperty("full_name")
        @Schema(description = "Họ tên nhân viên", example = "Nguyễn Văn B")
        String fullName,

        @JsonProperty("role_name")
        @Schema(description = "Tên vai trò", example = "Nhân viên trang trại")
        String roleName
) {
}
