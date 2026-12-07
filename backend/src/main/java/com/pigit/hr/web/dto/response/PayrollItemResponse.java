package com.pigit.hr.web.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Chi tiết phiếu lương và cấu hình lương của nhân viên")
public record PayrollItemResponse(
        @JsonProperty("payroll_id")
        @Schema(description = "ID phiếu lương", example = "1")
        Long payrollId,

        @JsonProperty("user_id")
        @Schema(description = "ID nhân viên", example = "3")
        Long userId,

        @JsonProperty("pay_year")
        @Schema(description = "Năm tính lương", example = "2026")
        Integer payYear,

        @JsonProperty("pay_month")
        @Schema(description = "Tháng tính lương", example = "11")
        Integer payMonth,

        @JsonProperty("total_work_days")
        @Schema(description = "Tổng số ngày công", example = "24.0")
        BigDecimal totalWorkDays,

        @JsonProperty("total_hours")
        @Schema(description = "Tổng số giờ làm việc", example = "192.00")
        BigDecimal totalHours,

        @JsonProperty("total_overtime_hours")
        @Schema(description = "Tổng số giờ tăng ca", example = "6.00")
        BigDecimal totalOvertimeHours,

        @JsonProperty("calculated_amount")
        @Schema(description = "Tiền lương hệ thống tính (VNĐ)", example = "7200000")
        Long calculatedAmount,

        @JsonProperty("adjustment_amount")
        @Schema(description = "Tiền điều chỉnh thêm/bớt (VNĐ)", example = "0")
        Long adjustmentAmount,

        @JsonProperty("adjustment_note")
        @Schema(description = "Ghi chú điều chỉnh", example = "Thưởng chuyên cần")
        String adjustmentNote,

        @JsonProperty("final_amount")
        @Schema(description = "Tổng lương thực nhận (VNĐ)", example = "7200000")
        Long finalAmount,

        @JsonProperty("status")
        @Schema(description = "Trạng thái phiếu lương (DRAFT, FINALIZED)", example = "DRAFT")
        String status,

        @JsonProperty("full_name")
        @Schema(description = "Họ và tên nhân viên", example = "Nguyễn Văn B")
        String fullName,

        @JsonProperty("phone")
        @Schema(description = "Số điện thoại", example = "0905123456")
        String phone,

        @JsonProperty("role_name")
        @Schema(description = "Tên vai trò", example = "Nhân viên trang trại")
        String roleName,

        @JsonProperty("salary_type")
        @Schema(description = "Hình thức tính lương (FIXED_DAILY, HOURLY)", example = "FIXED_DAILY")
        String salaryType,

        @JsonProperty("base_rate")
        @Schema(description = "Đơn giá lương cơ bản (VNĐ/ngày hoặc VNĐ/giờ)", example = "300000")
        Long baseRate,

        @JsonProperty("effective_from")
        @Schema(description = "Ngày bắt đầu áp dụng mức lương")
        LocalDate effectiveFrom,

        @JsonProperty("farm_count")
        @Schema(description = "Số lượng trang trại được phân công", example = "1")
        Long farmCount,

        @JsonProperty("assigned_farms")
        @Schema(description = "Danh sách tên trang trại phân công", example = "Trại Hòa Vang")
        String assignedFarms
) {
}
