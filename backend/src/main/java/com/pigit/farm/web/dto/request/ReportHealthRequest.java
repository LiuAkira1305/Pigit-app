package com.pigit.farm.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu báo cáo sức khỏe đàn heo và hao hụt")
public record ReportHealthRequest(
        @NotNull(message = "Mã đàn phân bổ là bắt buộc.")
        @Schema(description = "ID phân bổ đàn heo", example = "1")
        Long allocationId,

        @Min(value = 0, message = "Số con bệnh không được âm.")
        @Schema(description = "Số lượng heo có dấu hiệu bệnh", example = "2")
        Integer sickQty,

        @Min(value = 0, message = "Số con hao hụt không được âm.")
        @Schema(description = "Số lượng heo chết", example = "0")
        Integer deadQty,

        @Schema(description = "Triệu chứng hoặc nguyên nhân ghi nhận", example = "Heo ăn ít buổi sáng, cần bác sĩ thú y kiểm tra")
        String symptoms
) {
}
