package com.pigit.farm.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;

@Schema(description = "Yêu cầu xử lý cảnh báo sức khỏe đàn heo")
public record ResolveHealthRequest(
        @Schema(description = "Phác đồ điều trị", example = "Phun sát trùng chuồng, tiêm kháng viêm 3 ngày và pha điện giải")
        String treatmentNote,

        @Min(value = 0, message = "Chi phí điều trị không được âm.")
        @Schema(description = "Chi phí thuốc điều trị (VNĐ)", example = "1500000")
        Long treatmentCost
) {
}
