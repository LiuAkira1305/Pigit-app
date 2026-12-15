package com.pigit.sales.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.sales.application.ConfirmCounterSaleDraftHandler;
import com.pigit.sales.application.CounterSaleHandler;
import com.pigit.sales.application.CreateCounterSaleDraftHandler;
import com.pigit.sales.application.OrderService;
import com.pigit.sales.infrastructure.CounterSaleDraftRepository;
import com.pigit.sales.domain.OrderStatus;
import com.pigit.sales.web.dto.SalesDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Sales", description = "Đơn hàng và bán tại quầy.")
@RestController
@RequestMapping("/api/orders")
public class SalesController {

    private final OrderService orderService;
    private final CounterSaleHandler counterSaleHandler;
    private final CreateCounterSaleDraftHandler createCounterSaleDraftHandler;
    private final ConfirmCounterSaleDraftHandler confirmCounterSaleDraftHandler;
    private final CounterSaleDraftRepository counterSaleDraftRepository;

    public SalesController(
            OrderService orderService,
            CounterSaleHandler counterSaleHandler,
            CreateCounterSaleDraftHandler createCounterSaleDraftHandler,
            ConfirmCounterSaleDraftHandler confirmCounterSaleDraftHandler,
            CounterSaleDraftRepository counterSaleDraftRepository
    ) {
        this.orderService = orderService;
        this.counterSaleHandler = counterSaleHandler;
        this.createCounterSaleDraftHandler = createCounterSaleDraftHandler;
        this.confirmCounterSaleDraftHandler = confirmCounterSaleDraftHandler;
        this.counterSaleDraftRepository = counterSaleDraftRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','SHIPPER','CUSTOMER')")
    public OrderPageResponse listOrders(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return orderService.listOrders(principal, status, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF','SHIPPER','CUSTOMER')")
    public OrderResponse getOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return orderService.getOrder(principal, id);
    }

    @PostMapping("/app")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public OrderResponse createAppOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateAppOrderRequest body,
            HttpServletRequest request
    ) {
        return orderService.createAppOrder(principal, body, request.getRemoteAddr());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public OrderResponse createPhoneOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreatePhoneOrderRequest body,
            HttpServletRequest request
    ) {
        return orderService.createPhoneOrder(principal.userId(), body, request.getRemoteAddr());
    }

    /**
     * Bán tại quầy: trừ kho ngay + DEBT (luôn) + PAYMENT (nếu có tiền mặt).
     */
    @PostMapping("/counter-sale")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public CounterSaleResponse createCounterSale(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CounterSaleRequest body,
            HttpServletRequest request
    ) {
        return counterSaleHandler.handle(principal.userId(), body, request.getRemoteAddr());
    }

    /** Senior/NV lưu nháp bán tại quầy khi Admin đi vắng — chưa trừ kho. */
    @Operation(summary = "Lưu nháp bán tại quầy (chưa trừ kho)")
    @PostMapping("/counter-sale-drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public CounterSaleDraftCreatedResponse createCounterSaleDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CounterSaleRequest body,
            HttpServletRequest request
    ) {
        return createCounterSaleDraftHandler.handle(principal.userId(), body, request.getRemoteAddr());
    }

    /** Admin duyệt nháp bán tại quầy → trừ kho + DEBT (+ PAYMENT). */
    @Operation(summary = "Admin duyệt nháp bán tại quầy")
    @PostMapping("/counter-sale-drafts/{draftId}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public ConfirmCounterSaleDraftResponse confirmCounterSaleDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long draftId,
            HttpServletRequest request
    ) {
        return confirmCounterSaleDraftHandler.handle(principal.userId(), draftId, request.getRemoteAddr());
    }

    @GetMapping("/counter-sale-drafts/{draftId}/items")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public CounterSaleDraftItemsResponse counterSaleDraftItems(@PathVariable Long draftId) {
        List<CounterSaleDraftItemResponse> items = counterSaleDraftRepository.findItems(draftId).stream()
                .map(i -> new CounterSaleDraftItemResponse(i.productId(), i.qty(), i.unitPrice()))
                .toList();
        return new CounterSaleDraftItemsResponse(
                draftId,
                counterSaleDraftRepository.findCashAmount(draftId).orElse(0L),
                items
        );
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public OrderResponse confirmOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return orderService.confirmOrder(principal.userId(), id, request.getRemoteAddr());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','CUSTOMER')")
    public OrderResponse cancelOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody(required = false) CancelOrderRequest body,
            HttpServletRequest request
    ) {
        String reason = body != null ? body.reason() : null;
        return orderService.cancelOrder(principal, id, reason, request.getRemoteAddr());
    }

    @PostMapping("/{id}/reopen")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public OrderResponse reopenFailedOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return orderService.reopenFailedOrder(principal.userId(), id, request.getRemoteAddr());
    }
}
