package com.pigit.hr.web;

import com.pigit.hr.application.HrService;
import com.pigit.hr.web.dto.request.RecordTimesheetRequest;
import com.pigit.hr.web.dto.response.HrActionResponse;
import com.pigit.hr.web.dto.response.HrOverviewResponse;
import com.pigit.identity.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hr")
@Tag(name = "HR", description = "Quản lý chấm công, bảng lương nhân viên và thanh toán tiền chuyến tài xế")
public class HrController {

    private final HrService hrService;

    public HrController(HrService hrService) {
        this.hrService = hrService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF','SHIPPER')")
    @Operation(
            summary = "Lấy tổng quan nhân sự & bảng lương",
            description = "Trả về phiếu lương, chấm công gần nhất, tiền chuyến tài xế và danh sách nhân viên theo phân quyền."
    )
    public HrOverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return hrService.overview(principal);
    }

    @PostMapping("/timesheets")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','FARM_STAFF')")
    @Operation(
            summary = "Ghi nhận chấm công hôm nay",
            description = "Tạo hoặc cập nhật bản ghi chấm công trong ngày cho nhân viên (Admin có thể chấm hộ nhân viên khác)."
    )
    public HrActionResponse recordTimesheet(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RecordTimesheetRequest body,
            HttpServletRequest request
    ) {
        return hrService.recordTimesheet(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/payrolls/{id}/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Chốt phiếu lương tháng",
            description = "Admin xác nhận chốt phiếu lương sang trạng thái FINALIZED và ghi nhật ký kiểm toán."
    )
    public HrActionResponse finalizePayroll(
            @AuthenticationPrincipal UserPrincipal admin,
            @Parameter(description = "ID phiếu lương", example = "1") @PathVariable Long id,
            HttpServletRequest request
    ) {
        return hrService.finalizePayroll(admin.userId(), id, request.getRemoteAddr());
    }

    @PostMapping("/trips/{tripId}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Thanh toán tiền chuyến cho tài xế",
            description = "Admin xác nhận thanh toán tiền công chuyến giao hàng cho tài xế thông qua module Shipping."
    )
    public HrActionResponse payShipperTrip(
            @AuthenticationPrincipal UserPrincipal admin,
            @Parameter(description = "ID chuyến giao hàng", example = "5") @PathVariable Long tripId,
            HttpServletRequest request
    ) {
        return hrService.payShipperTrip(admin.userId(), tripId, request.getRemoteAddr());
    }
}
