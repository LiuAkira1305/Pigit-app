package com.pigit.shipping.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.application.CreateTripService;
import com.pigit.shipping.application.ResolveMismatchService;
import com.pigit.shipping.application.ShippingQueryService;
import com.pigit.shipping.application.UpdateStopStatusService;
import com.pigit.shipping.web.dto.request.CreateDeliveryOrderRequest;
import com.pigit.shipping.web.dto.request.CreateTripRequest;
import com.pigit.shipping.web.dto.request.UpdateStopStatusRequest;
import com.pigit.shipping.web.dto.response.CreateDeliveryOrderResponse;
import com.pigit.shipping.web.dto.response.CreateTripResponse;
import com.pigit.shipping.web.dto.response.ResolveMismatchResponse;
import com.pigit.shipping.web.dto.response.ShippingActionResponse;
import com.pigit.shipping.web.dto.response.ShippingOverviewResponse;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/logistics")
@Tag(name = "Shipping & Logistics", description = "Quản lý đơn giao xe tải, xếp chuyến tài xế, cập nhật điểm dừng và chốt đơn lệch")
public class ShippingController {

    private final ShippingQueryService shippingQueryService;
    private final SalesApi salesApi;
    private final CreateTripService createTripService;
    private final UpdateStopStatusService updateStopStatusService;
    private final ResolveMismatchService resolveMismatchService;

    public ShippingController(
            ShippingQueryService shippingQueryService,
            SalesApi salesApi,
            CreateTripService createTripService,
            UpdateStopStatusService updateStopStatusService,
            ResolveMismatchService resolveMismatchService
    ) {
        this.shippingQueryService = shippingQueryService;
        this.salesApi = salesApi;
        this.createTripService = createTripService;
        this.updateStopStatusService = updateStopStatusService;
        this.resolveMismatchService = resolveMismatchService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','SHIPPER')")
    @Operation(
            summary = "Lấy tổng quan giao vận & điều phối xe",
            description = "Trả về danh sách đơn hàng chờ xếp chuyến, các chuyến xe kèm điểm dừng và danh sách tài xế đang hoạt động."
    )
    public ShippingOverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return shippingQueryService.overview(principal);
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Operation(
            summary = "Tạo đơn hàng giao xe tải",
            description = "Tạo đơn hàng điện thoại/xe tải qua module Sales để chờ xếp chuyến giao hàng."
    )
    public CreateDeliveryOrderResponse createDeliveryOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateDeliveryOrderRequest body,
            HttpServletRequest request
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("customerId", body.customerId());
        if (body.note() != null) {
            payload.put("note", body.note());
        }
        List<Map<String, Object>> items = body.items().stream()
                .map(item -> Map.<String, Object>of(
                        "productId", item.productId(),
                        "qty", item.qty(),
                        "unitPrice", item.unitPrice()
                ))
                .toList();
        payload.put("items", items);

        Long orderId = salesApi.createPhoneOrder(principal.userId(), payload, request.getRemoteAddr());
        return new CreateDeliveryOrderResponse(orderId, "Đã tạo đơn giao xe tải #ORD-" + orderId + " thành công!");
    }

    @PostMapping("/trips")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Xếp chuyến giao hàng",
            description = "Gom các đơn hàng chờ giao thành một chuyến xe, phân công tài xế và chuyển trạng thái đơn sang DELIVERING."
    )
    public CreateTripResponse createTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateTripRequest body,
            HttpServletRequest request
    ) {
        return createTripService.create(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/stops/{stopId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SHIPPER')")
    @Operation(
            summary = "Cập nhật trạng thái điểm giao hàng",
            description = "Tài xế hoặc Admin cập nhật kết quả giao tại điểm dừng: DELIVERED (giao đủ), MISMATCH_QTY (giao lệch), hoặc FAILED (hẹn giao lại)."
    )
    public ShippingActionResponse updateStopStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @Parameter(description = "ID điểm dừng giao hàng", example = "15") @PathVariable Long stopId,
            @Valid @RequestBody UpdateStopStatusRequest body,
            HttpServletRequest request
    ) {
        return updateStopStatusService.update(
                principal.userId(), principal.roleCode(), stopId, body, request.getRemoteAddr()
        );
    }

    @PostMapping("/stops/{stopId}/resolve-mismatch")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Chốt đơn giao lệch số bao vào Sổ chính",
            description = "Admin xác nhận số bao thực nhận của điểm giao lệch, ghi công nợ thực tế vào Sổ chính và hoàn tất đơn hàng."
    )
    public ResolveMismatchResponse resolveMismatch(
            @AuthenticationPrincipal UserPrincipal admin,
            @Parameter(description = "ID điểm dừng giao lệch", example = "15") @PathVariable Long stopId,
            HttpServletRequest request
    ) {
        return resolveMismatchService.resolve(admin.userId(), stopId, request.getRemoteAddr());
    }
}
