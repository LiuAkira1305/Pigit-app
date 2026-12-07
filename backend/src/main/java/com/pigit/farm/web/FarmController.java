package com.pigit.farm.web;

import com.pigit.farm.application.FarmService;
import com.pigit.farm.web.dto.request.CreatePenRequest;
import com.pigit.farm.web.dto.request.HarvestRequest;
import com.pigit.farm.web.dto.request.LogFeedRequest;
import com.pigit.farm.web.dto.request.ReportHealthRequest;
import com.pigit.farm.web.dto.request.ResolveHealthRequest;
import com.pigit.farm.web.dto.response.CreatePenResponse;
import com.pigit.farm.web.dto.response.FarmOverviewResponse;
import com.pigit.farm.web.dto.response.HarvestResponse;
import com.pigit.farm.web.dto.response.LogFeedResponse;
import com.pigit.farm.web.dto.response.ReportHealthResponse;
import com.pigit.farm.web.dto.response.ResolveHealthResponse;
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
@RequestMapping("/api/farm")
@Tag(name = "Farm", description = "Quản lý trang trại, ô chuồng, cho ăn, sức khỏe và xuất chuồng đàn heo")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','FARM_STAFF')")
    @Operation(
            summary = "Lấy tổng quan trang trại",
            description = "Trả về danh sách trang trại, ô chuồng, đàn phân bổ, báo cáo sức khỏe và 15 nhật ký cho ăn gần nhất theo phân quyền người dùng."
    )
    public FarmOverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return farmService.overview(principal);
    }

    @PostMapping("/pens")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Thêm mới ô chuồng",
            description = "Tạo ô chuồng mới thuộc trang trại chỉ định và ghi nhật ký kiểm toán."
    )
    public CreatePenResponse createPen(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody CreatePenRequest body,
            HttpServletRequest request
    ) {
        return farmService.createPen(admin.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/feed-logs")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    @Operation(
            summary = "Ghi nhận cữ cho ăn",
            description = "Lưu nhật ký cho ăn theo đàn phân bổ và tự động trừ tồn kho cám tại trại."
    )
    public LogFeedResponse logFeed(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LogFeedRequest body,
            HttpServletRequest request
    ) {
        return farmService.logFeed(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/health-reports")
    @PreAuthorize("hasAnyRole('ADMIN','FARM_STAFF')")
    @Operation(
            summary = "Báo cáo sức khỏe đàn heo",
            description = "Ghi nhận số heo bệnh (gửi thông báo cho Admin) và/hoặc số heo hao hụt, cập nhật số lượng hiện tại của đàn."
    )
    public ReportHealthResponse reportHealth(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReportHealthRequest body,
            HttpServletRequest request
    ) {
        return farmService.reportHealth(principal, body, request.getRemoteAddr());
    }

    @PostMapping("/health-reports/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Xử lý cảnh báo sức khỏe",
            description = "Admin cập nhật phác đồ điều trị và chi phí thuốc cho báo cáo sức khỏe đàn heo."
    )
    public ResolveHealthResponse resolveHealth(
            @AuthenticationPrincipal UserPrincipal admin,
            @Parameter(description = "ID báo cáo sức khỏe", example = "1") @PathVariable Long id,
            @Valid @RequestBody ResolveHealthRequest body,
            HttpServletRequest request
    ) {
        return farmService.resolveHealth(admin.userId(), id, body, request.getRemoteAddr());
    }

    @PostMapping("/harvest")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Chốt xuất chuồng bán heo",
            description = "Ghi nhận sản lượng, doanh thu bán heo và cập nhật số lượng còn lại (đóng đàn nếu xuất hết)."
    )
    public HarvestResponse harvest(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody HarvestRequest body,
            HttpServletRequest request
    ) {
        return farmService.harvest(admin.userId(), body, request.getRemoteAddr());
    }
}
