package com.pigit.hr.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Thông tin một dòng chấm công hàng ngày")
public record TimesheetItemResponse(
        @JsonProperty("timesheet_id")
        @Schema(description = "ID bản ghi chấm công", example = "10")
        Long timesheetId,

        @JsonProperty("user_id")
        @Schema(description = "ID nhân viên", example = "3")
        Long userId,

        @JsonProperty("work_date")
        @Schema(description = "Ngày làm việc")
        LocalDate workDate,

        @JsonProperty("morning_worked")
        @Schema(description = "Có làm ca sáng", example = "true")
        Boolean morningWorked,

        @JsonProperty("afternoon_worked")
        @Schema(description = "Có làm ca chiều", example = "true")
        Boolean afternoonWorked,

        @JsonProperty("hours_worked")
        @Schema(description = "Tổng số giờ làm hành chính", example = "8.00")
        BigDecimal hoursWorked,

        @JsonProperty("overtime_hours")
        @Schema(description = "Số giờ tăng ca", example = "1.50")
        BigDecimal overtimeHours,

        @JsonProperty("note")
        @Schema(description = "Ghi chú chấm công", example = "Đủ ca làm việc trong ngày")
        String note,

        @JsonProperty("emp_name")
        @Schema(description = "Họ tên nhân viên", example = "Nguyễn Văn B")
        String empName,

        @JsonProperty("farm_name")
        @Schema(description = "Địa điểm làm việc", example = "Trại Hòa Vang")
        String farmName
) {
}
