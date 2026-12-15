package com.pigit.shipping;

import com.pigit.identity.UserPrincipal;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.application.OrderService;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.web.dto.SalesDtos.*;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shipping.application.*;
import com.pigit.shipping.web.dto.ShippingDtos.*;
import com.pigit.warehouse.application.ProductCatalogService;
import com.pigit.warehouse.application.StockIntakeService;
import com.pigit.warehouse.domain.Category;
import com.pigit.warehouse.domain.Supplier;
import com.pigit.warehouse.web.dto.WarehouseDtos.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class SalesShippingFlowIntegrationTest {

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
    private PayShipperTripService payShipperTripService;

    @Autowired
    private ProductCatalogService catalogService;

    @Autowired
    private StockIntakeService intakeService;

    @Autowired
    private LedgerApi ledgerApi;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void paidAppOrder_deductsStock_butDoesNotCreateDebt_andTripLockAndDoublePayAreEnforced() {
        Long adminId = findUserId("ADMIN");
        Long shipperId = findUserId("SHIPPER");
        Long customerId = findAnyCustomerId();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long prodA = createProductWithStock(adminId, "SA-" + suffix, 30, 300_000L);
        Long prodB = createProductWithStock(adminId, "SB-" + suffix, 30, 200_000L);

        // 1. App Order with PAID status -> AWAITING_CONFIRMATION -> Confirm -> PENDING
        UserPrincipal adminPrincipal = new UserPrincipal(adminId, "admin", "Admin", "ADMIN", "Chủ đại lý", false);
        OrderResponse paidOrder = orderService.createAppOrder(adminPrincipal, new CreateAppOrderRequest(
                customerId, PaymentStatus.PAID, LocalDate.of(2026, 12, 20), "Đã chuyển khoản",
                List.of(new OrderItemRequest(prodA, 5, 350_000L))
        ), "127.0.0.1");
        assertEquals("AWAITING_CONFIRMATION", paidOrder.orderStatus());
        assertEquals("PAID", paidOrder.paymentStatus());

        OrderResponse confirmedPaid = orderService.confirmOrder(adminId, paidOrder.orderId(), "127.0.0.1");
        assertEquals("PENDING", confirmedPaid.orderStatus());

        // 2. Phone Order (DEBT) with 2 products for MISMATCH_QTY test
        OrderResponse mismatchOrder = orderService.createPhoneOrder(adminId, new CreatePhoneOrderRequest(
                customerId, PaymentStatus.DEBT, LocalDate.of(2026, 12, 20), "Đơn 2 mặt hàng",
                List.of(
                        new OrderItemRequest(prodA, 10, 350_000L),
                        new OrderItemRequest(prodB, 8, 250_000L)
                )
        ), "127.0.0.1");
        assertEquals("PENDING", mismatchOrder.orderStatus());

        // 3. Phone Order (DEBT) for FAILED -> REOPEN test
        OrderResponse failOrder = orderService.createPhoneOrder(adminId, new CreatePhoneOrderRequest(
                customerId, PaymentStatus.DEBT, LocalDate.of(2026, 12, 20), "Đơn test fail",
                List.of(new OrderItemRequest(prodB, 2, 250_000L))
        ), "127.0.0.1");

        // 4. Create delivery trip with all 3 orders
        TripIdMessageResponse tripRes = createTripService.create(adminId, new CreateTripRequest(
                shipperId,
                450_000L,
                List.of(paidOrder.orderId(), mismatchOrder.orderId(), failOrder.orderId())
        ), "127.0.0.1");
        Long tripId = tripRes.tripId();

        Long stopPaid = findStopId(tripId, paidOrder.orderId());
        Long stopMismatch = findStopId(tripId, mismatchOrder.orderId());
        Long stopFail = findStopId(tripId, failOrder.orderId());

        // Cannot complete trip while stops are still PENDING
        BusinessException earlyComplete = assertThrows(BusinessException.class, () ->
                completeTripService.complete(adminId, tripId, "127.0.0.1")
        );
        assertEquals(ErrorCode.CONFLICT, earlyComplete.getErrorCode());

        // 5. Shipper delivers PAID order -> stock deducted (30 -> 25), NO ledger debt created!
        updateStopStatusService.update(shipperId, "SHIPPER", stopPaid,
                new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1");
        assertEquals(25, mainStock(prodA));
        assertFalse(ledgerApi.hasLedgerForOrder(paidOrder.orderId()), "PAID order must NOT create a debt ledger entry");

        // 6. Shipper reports per-line MISMATCH_QTY (prodA: 7, prodB: 6)
        updateStopStatusService.update(shipperId, "SHIPPER", stopMismatch, new UpdateStopStatusRequest(
                "MISMATCH_QTY",
                "Khách lấy bớt",
                null,
                List.of(
                        new StopMismatchItemRequest(prodA, 7),
                        new StopMismatchItemRequest(prodB, 6)
                ),
                null
        ), "127.0.0.1");
        // Stock not yet deducted before Admin resolves
        assertEquals(25, mainStock(prodA));
        assertEquals(30, mainStock(prodB));

        // Admin resolves mismatch -> deducts 7 of prodA (25 -> 18) & 6 of prodB (30 -> 24) + posts exact DEBT
        ResolveMismatchResponse resolved = resolveMismatchService.resolve(adminId, stopMismatch, "127.0.0.1");
        long expectedActual = 7 * 350_000L + 6 * 250_000L;
        assertEquals(expectedActual, resolved.actualAmount());
        assertEquals(18, mainStock(prodA));
        assertEquals(24, mainStock(prodB));
        assertTrue(ledgerApi.hasLedgerForOrder(mismatchOrder.orderId()));

        // 7. Shipper marks FAILED: blank reason rejected, valid reason accepted -> Admin reopens FAILED -> PENDING
        BusinessException blankFail = assertThrows(BusinessException.class, () ->
                updateStopStatusService.update(shipperId, "SHIPPER", stopFail,
                        new UpdateStopStatusRequest("FAILED", null, null, null, "   "), "127.0.0.1")
        );
        assertEquals(ErrorCode.VALIDATION_ERROR, blankFail.getErrorCode());

        updateStopStatusService.update(shipperId, "SHIPPER", stopFail,
                new UpdateStopStatusRequest("FAILED", null, null, null, "Khách đóng cửa trại"), "127.0.0.1");
        OrderResponse reopened = orderService.reopenFailedOrder(adminId, failOrder.orderId(), "127.0.0.1");
        assertEquals("PENDING", reopened.orderStatus());

        // 8. Complete & lock trip -> COMPLETED_LOCKED
        CompleteTripResponse completed = completeTripService.complete(adminId, tripId, "127.0.0.1");
        assertEquals("COMPLETED_LOCKED", completed.tripStatus());

        // Further updates on locked trip are blocked with TRIP_LOCKED
        BusinessException lockedEx = assertThrows(BusinessException.class, () ->
                updateStopStatusService.update(adminId, "ADMIN", stopFail,
                        new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1")
        );
        assertEquals(ErrorCode.TRIP_LOCKED, lockedEx.getErrorCode());

        // 9. Pay shipper trip with Admin's paymentAmount, and block double payment
        var paidTrip = payShipperTripService.pay(adminId, tripId, 520_000L, "127.0.0.1");
        assertEquals(520_000L, paidTrip.paymentAmount());
        assertEquals("PAID", paidTrip.paymentStatus());

        BusinessException doublePay = assertThrows(BusinessException.class, () ->
                payShipperTripService.pay(adminId, tripId, 520_000L, "127.0.0.1")
        );
        assertEquals(ErrorCode.CONFLICT, doublePay.getErrorCode());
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

    private int mainStock(Long productId) {
        return jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE product_id = ? AND farm_id IS NULL",
                Integer.class, productId
        );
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
