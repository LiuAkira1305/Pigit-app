package com.pigit.hr.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Tổng quan dữ liệu nhân sự, chấm công, bảng lương và tiền chuyến tài xế")
public record HrOverviewResponse(
        @Schema(description = "Danh sách phiếu lương")
        List<PayrollItemResponse> payrolls,

        @Schema(description = "Danh sách chấm công gần nhất")
        List<TimesheetItemResponse> timesheets,

        @Schema(description = "Danh sách chuyến giao hàng của tài xế")
        List<ShipperTripItemResponse> shipperTrips,

        @Schema(description = "Danh sách nhân viên khả dụng để chấm công")
        List<StaffOptionResponse> staffOptions
) {
}
