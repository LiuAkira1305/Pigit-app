package com.pigit.hr.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

@Schema(description = "Yêu cầu ghi nhận chấm công hàng ngày")
public record RecordTimesheetRequest(
        @Schema(description = "ID nhân viên được chấm công (chỉ Admin mới được chấm hộ người khác)", example = "3")
        Long userId,

        @Schema(description = "Có làm ca sáng hay không", example = "true")
        Boolean morning,

        @Schema(description = "Có làm ca chiều hay không", example = "true")
        Boolean afternoon,

        @DecimalMin(value = "0.0", message = "Số giờ tăng ca không được âm.")
        @Schema(description = "Số giờ tăng ca trong ngày", example = "1.5")
        Double otHours,

        @Schema(description = "ID trang trại làm việc (null nếu làm ở cửa hàng chính)", example = "1")
        Long farmId,

        @Size(max = 255, message = "Ghi chú không được vượt quá 255 ký tự.")
        @Schema(description = "Ghi chú chấm công", example = "Đủ ca làm việc trong ngày")
        String note
) {
}
