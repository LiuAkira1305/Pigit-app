package com.pigit.sales;

import com.pigit.ledger.LedgerApi;
import com.pigit.ledger.application.RecordPaymentHandler;
import com.pigit.ledger.web.dto.LedgerDtos.RecordPaymentResponse;
import com.pigit.sales.application.CounterSaleHandler;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleRequest;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleResponse;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class CounterSaleFlowIntegrationTest {

    @Autowired
    private CounterSaleHandler counterSaleHandler;

    @Autowired
    private RecordPaymentHandler recordPaymentHandler;

    @Autowired
    private ProductCatalogService catalogService;

    @Autowired
    private StockIntakeService intakeService;

    @Autowired
    private LedgerApi ledgerApi;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void counterSale_fullCredit_deductsStock_postsDebtOnly() {
        Long adminId = findUserId("ADMIN");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long unitPrice = 350_000L;
        int qty = 5;
        Long customerId = findAnyCustomerId();

        Long productId = createProductWithStock(adminId, "CS-D-" + suffix, 20, 300_000L);
        long debtBefore = currentDebt(customerId);

        CounterSaleResponse res = counterSaleHandler.handle(adminId, new CounterSaleRequest(
                customerId, 0L, "5 bao SS mua nợ tại quầy",
                List.of(new OrderItemRequest(productId, qty, unitPrice))
        ), "127.0.0.1");

        assertEquals(qty * unitPrice, res.totalAmount());
        assertEquals(0L, res.cashAmount());
        assertEquals("DEBT", res.paymentStatus());
        assertNotNull(res.debtLedgerId());
        assertNull(res.paymentLedgerId());
        assertEquals(15, mainStock(productId));
        assertTrue(ledgerApi.hasLedgerForOrder(res.orderId()));
        assertEquals(debtBefore + qty * unitPrice, currentDebt(customerId));
        assertEquals(res.remainingDebtAfter(), currentDebt(customerId));
    }

    @Test
    void counterSale_fullCash_postsDebtAndPayment_netDebtUnchanged() {
        Long adminId = findUserId("ADMIN");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long unitPrice = 400_000L;
        int qty = 5;
        long total = qty * unitPrice;
        Long customerId = findAnyCustomerId();

        Long productId = createProductWithStock(adminId, "CS-C-" + suffix, 20, 300_000L);
        long debtBefore = currentDebt(customerId);

        CounterSaleResponse res = counterSaleHandler.handle(adminId, new CounterSaleRequest(
                customerId, total, "5 bao SS trả đủ tiền mặt",
                List.of(new OrderItemRequest(productId, qty, unitPrice))
        ), "127.0.0.1");

        assertEquals("PAID", res.paymentStatus());
        assertNotNull(res.debtLedgerId());
        assertNotNull(res.paymentLedgerId());
        assertEquals(15, mainStock(productId));
        assertEquals(debtBefore, currentDebt(customerId));
        assertEquals(debtBefore, res.remainingDebtAfter());
        assertEquals(1, countLedgersForOrder(res.orderId()));
    }

    @Test
    void counterSale_partialCash_debtIncreasesByUnpaidPortion() {
        Long adminId = findUserId("ADMIN");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long unitPrice = 200_000L;
        int qty = 10;
        long total = qty * unitPrice;
        long cash = 500_000L;
        Long customerId = findAnyCustomerId();

        Long productId = createProductWithStock(adminId, "CS-P-" + suffix, 20, 150_000L);
        long debtBefore = currentDebt(customerId);

        CounterSaleResponse res = counterSaleHandler.handle(adminId, new CounterSaleRequest(
                customerId, cash, "Trả một phần tại quầy",
                List.of(new OrderItemRequest(productId, qty, unitPrice))
        ), "127.0.0.1");

        assertEquals("DEBT", res.paymentStatus());
        assertNotNull(res.debtLedgerId());
        assertNotNull(res.paymentLedgerId());
        assertEquals(10, mainStock(productId));
        assertEquals(debtBefore + (total - cash), currentDebt(customerId));
    }

    @Test
    void settleDebt_returnsPreviousAndRemainingDebt_withoutTouchingStock() {
        Long adminId = findUserId("ADMIN");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long unitPrice = 300_000L;
        int qty = 4;
        long total = qty * unitPrice;
        Long customerId = findAnyCustomerId();

        Long productId = createProductWithStock(adminId, "CS-S-" + suffix, 20, 250_000L);
        counterSaleHandler.handle(adminId, new CounterSaleRequest(
                customerId, 0L, "Tạo nợ để settle",
                List.of(new OrderItemRequest(productId, qty, unitPrice))
        ), "127.0.0.1");

        int stockAfterSale = mainStock(productId);
        long debtBeforeSettle = currentDebt(customerId);
        long payAmount = Math.min(total / 2, debtBeforeSettle);

        RecordPaymentResponse settle = recordPaymentHandler.handle(
                adminId, customerId, payAmount, "Khách trả nợ một phần", "127.0.0.1"
        );

        assertEquals(payAmount, settle.amountPaid());
        assertEquals(debtBeforeSettle, settle.previousDebt());
        assertEquals(debtBeforeSettle - payAmount, settle.remainingDebt());
        assertEquals(stockAfterSale, mainStock(productId), "Settle must not change stock");
        assertTrue(settle.message().contains("Còn nợ"));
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

    private long currentDebt(Long customerId) {
        return ledgerApi.getCustomerBalance(customerId)
                .map(LedgerApi.CustomerBalance::currentDebt)
                .orElse(0L);
    }

    private int countLedgersForOrder(Long orderId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM main_ledgers WHERE order_id = ?",
                Integer.class, orderId
        );
        return count != null ? count : 0;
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
