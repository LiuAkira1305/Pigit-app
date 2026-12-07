package com.pigit.shipping.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.application.CreateTripService;
import com.pigit.shipping.application.ResolveMismatchService;
import com.pigit.shipping.application.ShippingQueryService;
import com.pigit.shipping.application.UpdateStopStatusService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/logistics")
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
    public Map<String, Object> overview(@AuthenticationPrincipal UserPrincipal principal) {
        return shippingQueryService.overview(principal);
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public Map<String, Object> createDeliveryOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long orderId = salesApi.createPhoneOrder(principal.userId(), body, request.getRemoteAddr());
        return Map.of("orderId", orderId, "message", "Đã tạo đơn giao xe tải #ORD-" + orderId + " thành công!");
    }

    @PostMapping("/trips")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> createTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return createTripService.create(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/stops/{stopId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SHIPPER')")
    public Map<String, Object> updateStopStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long stopId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return updateStopStatusService.update(
                principal.userId(), principal.roleCode(), stopId, body, request.getRemoteAddr()
        );
    }

    @PostMapping("/stops/{stopId}/resolve-mismatch")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> resolveMismatch(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long stopId,
            HttpServletRequest request
    ) {
        return resolveMismatchService.resolve(admin.userId(), stopId, request.getRemoteAddr());
    }
}