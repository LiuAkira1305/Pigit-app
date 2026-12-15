package com.pigit.sales;

import com.pigit.sales.application.ConfirmCounterSaleDraftHandler;
import com.pigit.sales.application.CreateCounterSaleDraftHandler;
import com.pigit.sales.web.dto.SalesDtos.*;
import com.pigit.shared.exception.BusinessException;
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
class CounterSaleDraftFlowIntegrationTest {

    @Autowired
    private CreateCounterSaleDraftHandler createCounterSaleDraftHandler;

    @Autowired
    private ConfirmCounterSaleDraftHandler confirmCounterSaleDraftHandler;

    @Autowired
    private ProductCatalogService catalogService;

    @Autowired
    private StockIntakeService intakeService;

    @Autowired
    private com.pigit.ledger.LedgerApi ledgerApi;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seniorDraft_thenAdminConfirm_deductsStock_andPostsDebtPayment() {
        Long seniorId = findUserId("SENIOR_STAFF");
        Long adminId = findUserId("ADMIN");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        long unitPrice = 250_000L;
        int qty = 4;
        long total = qty * unitPrice;
        long cash = 400_000L;
        Long customerId = findAnyCustomerId();

        Long productId = createProductWithStock(adminId, "CD-" + suffix, 20, 200_000L);
        long debtBefore = currentDebt(customerId);
        int stockBefore = mainStock(productId);

        CounterSaleDraftCreatedResponse created = createCounterSaleDraftHandler.handle(seniorId, new CounterSaleRequest(
                customerId, cash, "Admin đi vắng — Senior ghi nháp",
                List.of(new OrderItemRequest(productId, qty, unitPrice))
        ), "127.0.0.1");

        Long draftId = created.draftId();
        assertEquals(stockBefore, mainStock(productId), "Draft must not deduct stock yet");
        assertEquals(debtBefore, currentDebt(customerId), "Draft must not change debt yet");
        assertEquals("COUNTER_SALE", jdbc.queryForObject(
                "SELECT draft_kind FROM draft_ledgers WHERE draft_id = ?", String.class, draftId
        ));
        assertEquals("PENDING", jdbc.queryForObject(
                "SELECT status FROM draft_ledgers WHERE draft_id = ?", String.class, draftId
        ));

        ConfirmCounterSaleDraftResponse confirmed = confirmCounterSaleDraftHandler.handle(adminId, draftId, "127.0.0.1");
        assertEquals(stockBefore - qty, mainStock(productId));
        assertEquals(debtBefore + (total - cash), currentDebt(customerId));
        assertNotNull(confirmed.orderId());
        assertNotNull(confirmed.debtLedgerId());
        assertNotNull(confirmed.paymentLedgerId());
        assertEquals("CONFIRMED", jdbc.queryForObject(
                "SELECT status FROM draft_ledgers WHERE draft_id = ?", String.class, draftId
        ));

        assertThrows(BusinessException.class, () ->
                confirmCounterSaleDraftHandler.handle(adminId, draftId, "127.0.0.1")
        );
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
                .map(com.pigit.ledger.LedgerApi.CustomerBalance::currentDebt)
                .orElse(0L);
    }

    private Long findUserId(String roleCode) {
        return jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = ? LIMIT 1",
                Long.class, roleCode
        );
    }

    private Long findAnyCustomerId() {
        return jdbc.queryForObject("SELECT customer_id FROM customers WHERE is_active = TRUE LIMIT 1", Long.class);
    }

}
