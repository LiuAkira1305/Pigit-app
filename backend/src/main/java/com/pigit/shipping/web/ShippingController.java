package com.pigit.shipping.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.application.*;
import com.pigit.shipping.web.dto.ShippingDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Shipping", description = "Giao hàng, chuyến xe và điểm dừng.")
@RestController
@RequestMapping("/api/logistics")
public class ShippingController {

    private final ShippingQueryService shippingQueryService;
    private final SalesApi salesApi;
    private final CreateTripService createTripService;
    private final UpdateStopStatusService updateStopStatusService;
    private final ResolveMismatchService resolveMismatchService;
    private final CompleteTripService completeTripService;
    private final PayShipperTripService payShipperTripService;

    public ShippingController(
            ShippingQueryService shippingQueryService,
            SalesApi salesApi,
            CreateTripService createTripService,
            UpdateStopStatusService updateStopStatusService,
            ResolveMismatchService resolveMismatchService,
            CompleteTripService completeTripService,
            PayShipperTripService payShipperTripService
    ) {
        this.shippingQueryService = shippingQueryService;
        this.salesApi = salesApi;
        this.createTripService = createTripService;
        this.updateStopStatusService = updateStopStatusService;
        this.resolveMismatchService = resolveMismatchService;
        this.completeTripService = completeTripService;
        this.payShipperTripService = payShipperTripService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','SHIPPER')")
    public LogisticsOverviewResponse overview(@AuthenticationPrincipal UserPrincipal principal) {
        return shippingQueryService.overview(principal);
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public OrderIdMessageResponse createDeliveryOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateDeliveryOrderRequest body,
            HttpServletRequest request
    ) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (DeliveryOrderItemRequest item : body.items()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("productId", item.productId());
            row.put("qty", item.qty());
            row.put("unitPrice", item.unitPrice());
            items.add(row);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("customerId", body.customerId());
        if (body.paymentStatus() != null) {
            payload.put("paymentStatus", body.paymentStatus());
        }
        payload.put("expectedReceiveDate", body.expectedReceiveDate());
        payload.put("note", body.note());
        payload.put("items", items);

        Long orderId = salesApi.createPhoneOrder(principal.userId(), payload, request.getRemoteAddr());
        return new OrderIdMessageResponse(orderId, "Đã tạo đơn giao xe tải #ORD-" + orderId + " thành công!");
    }

    @PostMapping("/trips")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public TripIdMessageResponse createTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateTripRequest body,
            HttpServletRequest request
    ) {
        return createTripService.create(principal.userId(), body, request.getRemoteAddr());
    }

    @PostMapping("/trips/{tripId}/complete")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','SHIPPER')")
    public CompleteTripResponse completeTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long tripId,
            HttpServletRequest request
    ) {
        return completeTripService.complete(principal.userId(), tripId, request.getRemoteAddr());
    }

    @PostMapping("/trips/{tripId}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    public PayTripResponse payTrip(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long tripId,
            @Valid @RequestBody(required = false) PayTripRequest body,
            HttpServletRequest request
    ) {
        Long paymentAmount = body != null ? body.paymentAmount() : null;
        return payShipperTripService.pay(admin.userId(), tripId, paymentAmount, request.getRemoteAddr());
    }

    @Operation(summary = "Cập nhật trạng thái điểm giao (DELIVERED / MISMATCH_QTY / FAILED)")
    @PostMapping("/stops/{stopId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SHIPPER')")
    public StopDeliveredResponse updateStopStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long stopId,
            @Valid @RequestBody UpdateStopStatusRequest body,
            HttpServletRequest request
    ) {
        return updateStopStatusService.update(
                principal.userId(), principal.roleCode(), stopId, body, request.getRemoteAddr()
        );
    }

    @PostMapping("/stops/{stopId}/resolve-mismatch")
    @PreAuthorize("hasRole('ADMIN')")
    public ResolveMismatchResponse resolveMismatch(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long stopId,
            HttpServletRequest request
    ) {
        return resolveMismatchService.resolve(admin.userId(), stopId, request.getRemoteAddr());
    }
}
