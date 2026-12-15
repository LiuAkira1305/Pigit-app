package com.pigit.shipping;

import com.pigit.identity.UserPrincipal;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.application.OrderService;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.web.dto.SalesDtos.CreateAppOrderRequest;
import com.pigit.sales.web.dto.SalesDtos.CreatePhoneOrderRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderResponse;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shipping.application.CompleteTripService;
import com.pigit.shipping.application.CreateTripService;
import com.pigit.shipping.application.ResolveMismatchService;
import com.pigit.shipping.application.UpdateStopStatusService;
import com.pigit.shipping.web.dto.ShippingDtos.CompleteTripResponse;
import com.pigit.shipping.web.dto.ShippingDtos.CreateTripRequest;
import com.pigit.shipping.web.dto.ShippingDtos.StopMismatchItemRequest;
import com.pigit.shipping.web.dto.ShippingDtos.TripIdMessageResponse;
import com.pigit.shipping.web.dto.ShippingDtos.UpdateStopStatusRequest;
import com.pigit.support.MysqlIntegrationTest;
import com.pigit.support.MysqlTestcontainers;
import com.pigit.warehouse.application.ProductCatalogService;
import com.pigit.warehouse.application.StockIntakeService;
import com.pigit.warehouse.domain.Category;
import com.pigit.warehouse.domain.Supplier;
import com.pigit.warehouse.web.dto.WarehouseDtos.CategoryRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.CreateProductRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeLineRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.SupplierRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MysqlIntegrationTest
class ShipperDeliveryTestcontainersIntegrationTest extends MysqlTestcontainers {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CreateTripService createTripService;

    @Autowired
    private UpdateStopStatusService updateStopStatusService;

    @Autowired
    private ResolveMismatchService resolveMismatchService;

    @Autowired
    private CompleteTripService completeTripService;

    @Autowired
    private ProductCatalogService catalogService;

    @Autowired
    private StockIntakeService intakeService;

    @Autowired
    private LedgerApi ledgerApi;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void shipperDeliveryFlow_debtPaidMismatchFailed_retryAndIdempotency() {
        Long adminId = findUserId("ADMIN");
        Long shipperId = findUserId("SHIPPER");
        Long customerId = findAnyCustomerId();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long prodA = createProductWithStock(adminId, "TC-A-" + suffix, 40, 300_000L);
        Long prodB = createProductWithStock(adminId, "TC-B-" + suffix, 40, 200_000L);

        UserPrincipal adminPrincipal = new UserPrincipal(adminId, "admin", "Admin", "ADMIN", "Chủ đại lý", false);

        OrderResponse paidOrder = orderService.createAppOrder(adminPrincipal, new CreateAppOrderRequest(
                customerId, PaymentStatus.PAID, LocalDate.of(2026, 12, 20), "Đã chuyển khoản",
                List.of(new OrderItemRequest(prodA, 4, 350_000L))
        ), "127.0.0.1");
        orderService.confirmOrder(adminId, paidOrder.orderId(), "127.0.0.1");

        OrderResponse debtOrder = orderService.createPhoneOrder(adminId, new CreatePhoneOrderRequest(
                customerId, PaymentStatus.DEBT, LocalDate.of(2026, 12, 20), "Đơn TC DEBT",
                List.of(new OrderItemRequest(prodB, 3, 250_000L))
        ), "127.0.0.1");

        OrderResponse mismatchOrder = orderService.createPhoneOrder(adminId, new CreatePhoneOrderRequest(
                customerId, PaymentStatus.DEBT, LocalDate.of(2026, 12, 20), "Đơn TC mismatch",
                List.of(
                        new OrderItemRequest(prodA, 6, 350_000L),
                        new OrderItemRequest(prodB, 5, 250_000L)
                )
        ), "127.0.0.1");

        OrderResponse failOrder = orderService.createPhoneOrder(adminId, new CreatePhoneOrderRequest(
                customerId, PaymentStatus.DEBT, LocalDate.of(2026, 12, 20), "Đơn TC fail",
                List.of(new OrderItemRequest(prodB, 2, 250_000L))
        ), "127.0.0.1");

        TripIdMessageResponse tripRes = createTripService.create(adminId, new CreateTripRequest(
                shipperId,
                400_000L,
                List.of(paidOrder.orderId(), debtOrder.orderId(), mismatchOrder.orderId(), failOrder.orderId())
        ), "127.0.0.1");
        Long tripId = tripRes.tripId();

        Long stopPaid = findStopId(tripId, paidOrder.orderId());
        Long stopDebt = findStopId(tripId, debtOrder.orderId());
        Long stopMismatch = findStopId(tripId, mismatchOrder.orderId());
        Long stopFail = findStopId(tripId, failOrder.orderId());

        updateStopStatusService.update(shipperId, "SHIPPER", stopPaid,
                new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1");
        assertFalse(ledgerApi.hasLedgerForOrder(paidOrder.orderId()));

        updateStopStatusService.update(shipperId, "SHIPPER", stopDebt,
                new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1");
        assertTrue(ledgerApi.hasLedgerForOrder(debtOrder.orderId()));

        BusinessException duplicateDeliver = assertThrows(BusinessException.class, () ->
                updateStopStatusService.update(shipperId, "SHIPPER", stopDebt,
                        new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1")
        );
        assertEquals(ErrorCode.CONFLICT, duplicateDeliver.getErrorCode());

        updateStopStatusService.update(shipperId, "SHIPPER", stopMismatch, new UpdateStopStatusRequest(
                "MISMATCH_QTY",
                "Thiếu hàng",
                null,
                List.of(
                        new StopMismatchItemRequest(prodA, 4),
                        new StopMismatchItemRequest(prodB, 5)
                ),
                null
        ), "127.0.0.1");
        resolveMismatchService.resolve(adminId, stopMismatch, "127.0.0.1");
        assertTrue(ledgerApi.hasLedgerForOrder(mismatchOrder.orderId()));

        updateStopStatusService.update(shipperId, "SHIPPER", stopFail,
                new UpdateStopStatusRequest("FAILED", null, null, null, "Trại đóng cửa"), "127.0.0.1");
        OrderResponse reopened = orderService.reopenFailedOrder(adminId, failOrder.orderId(), "127.0.0.1");
        assertEquals("PENDING", reopened.orderStatus());

        BusinessException cannotRetryFailedStop = assertThrows(BusinessException.class, () ->
                updateStopStatusService.update(shipperId, "SHIPPER", stopFail,
                        new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1")
        );
        assertEquals(ErrorCode.CONFLICT, cannotRetryFailedStop.getErrorCode());

        CompleteTripResponse completed = completeTripService.complete(adminId, tripId, "127.0.0.1");
        assertThat(completed.tripStatus()).isEqualTo("COMPLETED_LOCKED");
    }

    private Long createProductWithStock(Long adminId, String code, int qty, long unitCost) {
        Category cat = catalogService.createCategory(adminId, new CategoryRequest("Cat-" + code), "127.0.0.1");
        Supplier sup = catalogService.createSupplier(adminId, new SupplierRequest("Sup-" + code, "0900000000"), "127.0.0.1");
        Long productId = catalogService.createProduct(adminId, new CreateProductRequest(
                code, "Product " + code, cat.getCategoryId(), sup.getSupplierId(),
                "bao", new BigDecimal("25.00"), unitCost, unitCost + 50_000L, 5
        ), "127.0.0.1").productId();
        intakeService.intake(adminId, new StockIntakeRequest(
                sup.getSupplierId(), LocalDate.of(2026, 12, 1), "Seed stock",
                List.of(new StockIntakeLineRequest(productId, qty, unitCost, null, LocalDate.of(2026, 11, 1)))
        ), "127.0.0.1");
        return productId;
    }

    private Long findStopId(Long tripId, Long orderId) {
        return jdbc.queryForObject(
                "SELECT stop_id FROM trip_stops WHERE trip_id = ? AND order_id = ?",
                Long.class, tripId, orderId
        );
    }

    private Long findUserId(String roleCode) {
        return jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = ? AND u.is_active = TRUE LIMIT 1",
                Long.class, roleCode
        );
    }

    private Long findAnyCustomerId() {
        return jdbc.queryForObject("SELECT customer_id FROM customers ORDER BY customer_id ASC LIMIT 1", Long.class);
    }
}