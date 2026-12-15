package com.pigit.hr.web.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class HrDtos {

    private HrDtos() {
    }

    public record SalaryConfigRequest(
            @NotNull(message = "Thiếu mã nhân viên.")
            Long userId,
            @NotBlank(message = "Loại lương là bắt buộc.")
            String salaryType,
            @NotNull @Min(value = 0, message = "Mức lương cơ bản không được âm.")
            Long baseRate,
            @DecimalMin(value = "1.0", message = "Hệ số tăng ca phải >= 1.")
            Double overtimeMultiplier,
            @DecimalMin(value = "0.01", message = "Số giờ chuẩn/ngày phải > 0.")
            Double standardHoursPerDay,
            @NotNull(message = "Ngày hiệu lực là bắt buộc.")
            LocalDate effectiveFrom
    ) {
    }

    public record GeneratePayrollRequest(
            @NotNull @Min(2000) @Max(2100) Integer payYear,
            @NotNull @Min(1) @Max(12) Integer payMonth,
            Long userId
    ) {
    }

    public record AdjustPayrollRequest(
            @NotNull Long adjustmentAmount,
            @Size(max = 500) String adjustmentNote
    ) {
    }

    public record TimesheetRequest(
            Long userId,
            LocalDate workDate,
            Boolean morning,
            Boolean afternoon,
            Double hoursWorked,
            Double otHours,
            Long farmId,
            @Size(max = 255) String note
    ) {
    }

    public record PayShipperTripRequest(Long paymentAmount) {
    }

    @Schema(description = "Tổng quan nhân sự (bảng lương, chấm công, chuyến shipper).")
    public record HrOverviewResponse(
            List<JsonNode> payrolls,
            List<JsonNode> timesheets,
            List<JsonNode> shipperTrips,
            List<JsonNode> salaryConfigs,
            List<JsonNode> staffOptions
    ) {
    }

    public record SalaryConfigCreateResponse(
            Long configId,
            Long userId,
            String salaryType,
            String effectiveFrom,
            String message
    ) {
    }

    public record ConfigIdMessageResponse(Long configId, String message) {
    }

    public record TimesheetRecordedResponse(Long userId, String workDate, String message) {
    }

    public record GeneratedPayrollLine(
            Long payrollId,
            Long userId,
            Long calculatedAmount,
            Double totalWorkDays,
            Double totalHours
    ) {
    }

    public record GeneratePayrollsResponse(
            Integer payYear,
            Integer payMonth,
            Integer count,
            List<GeneratedPayrollLine> payrolls,
            String message
    ) {
    }

    public record PayrollAdjustResponse(Long payrollId, Long adjustmentAmount, String message) {
    }

    public record PayrollIdMessageResponse(Long payrollId, String message) {
    }

    public record PayShipperTripResponse(
            Long tripId,
            String tripCode,
            Long paymentAmount,
            String paymentStatus,
            String message
    ) {
    }
}
