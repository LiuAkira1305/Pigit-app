package com.pigit.warehouse;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.warehouse.application.ProductCatalogService;
import com.pigit.warehouse.application.StockAdjustmentService;
import com.pigit.warehouse.application.StockIntakeService;
import com.pigit.warehouse.application.StockTransferService;
import com.pigit.warehouse.domain.Category;
import com.pigit.warehouse.domain.Product;
import com.pigit.warehouse.domain.Supplier;
import com.pigit.warehouse.infrastructure.ProductJpaRepository;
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
class WarehouseFlowIntegrationTest {

    @Autowired
    private ProductCatalogService catalogService;

    @Autowired
    private StockIntakeService intakeService;

    @Autowired
    private StockTransferService transferService;

    @Autowired
    private StockAdjustmentService adjustmentService;

    @Autowired
    private WarehouseApi warehouseApi;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void catalogCrudAndCreateProductUsesRealCategoryAndSupplier() {
        Long adminId = findUserId("ADMIN");
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Category cat = catalogService.createCategory(adminId, new CategoryRequest("Cat-" + suffix), "127.0.0.1");
        Category updatedCat = catalogService.updateCategory(adminId, cat.getCategoryId(), new CategoryRequest("CatUpd-" + suffix), "127.0.0.1");
        assertEquals("CatUpd-" + suffix, updatedCat.getCategoryName());

        Supplier sup = catalogService.createSupplier(adminId, new SupplierRequest("Sup-" + suffix, "0901234567"), "127.0.0.1");
        Supplier updatedSup = catalogService.updateSupplier(adminId, sup.getSupplierId(), new SupplierRequest("SupUpd-" + suffix, "0907654321"), "127.0.0.1");
        assertEquals("SupUpd-" + suffix, updatedSup.getSupplierName());

        String code = "PRD-" + suffix.toUpperCase();
        var created = catalogService.createProduct(adminId, new CreateProductRequest(
                code, "Cám test " + suffix, cat.getCategoryId(), sup.getSupplierId(),
                "bao", new BigDecimal("25.00"), 300_000L, 340_000L, 5
        ), "127.0.0.1");
        Long productId = created.productId();

        Product saved = productJpaRepository.findById(productId).orElseThrow();
        assertEquals(cat.getCategoryId(), saved.getCategoryId());
        assertEquals(sup.getSupplierId(), saved.getSupplierId());
        assertTrue(saved.isActive());

        // Update product
        catalogService.updateProduct(adminId, productId, new UpdateProductRequest(
                "Cám test updated " + suffix, cat.getCategoryId(), sup.getSupplierId(),
                "bao", new BigDecimal("25.00"), 310_000L, 355_000L, 10
        ), "127.0.0.1");
        Product afterUpdate = productJpaRepository.findById(productId).orElseThrow();
        assertEquals(355_000L, afterUpdate.getSalePrice());

        // Soft delete product
        catalogService.softDeleteProduct(adminId, productId, "127.0.0.1");
        Product afterDelete = productJpaRepository.findById(productId).orElseThrow();
        assertFalse(afterDelete.isActive());
    }

    @Test
    void fifoSaleDeduction_insufficientStockRejected_andZeroDriftBetweenInventoryAndMovements() {
        Long adminId = findUserId("ADMIN");
        Long farmId = findAnyFarmId();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Category cat = catalogService.createCategory(adminId, new CategoryRequest("FifoCat-" + suffix), "127.0.0.1");
        Supplier sup = catalogService.createSupplier(adminId, new SupplierRequest("FifoSup-" + suffix, "0909999999"), "127.0.0.1");

        Long prodA = catalogService.createProduct(adminId, new CreateProductRequest(
                "FA-" + suffix, "Cám FIFO A " + suffix, cat.getCategoryId(), sup.getSupplierId(),
                "bao", new BigDecimal("25.00"), 300_000L, 350_000L, 5
        ), "127.0.0.1").productId();

        Long prodB = catalogService.createProduct(adminId, new CreateProductRequest(
                "FB-" + suffix, "Cám FIFO B " + suffix, cat.getCategoryId(), sup.getSupplierId(),
                "bao", new BigDecimal("25.00"), 280_000L, 330_000L, 5
        ), "127.0.0.1").productId();

        // Intake Lot 1 (older mfgDate -> earlier expiryDate) = 10 bags
        var batch1 = intakeService.intake(adminId, new StockIntakeRequest(
                sup.getSupplierId(), LocalDate.of(2026, 12, 1), "Lot 1 older",
                List.of(new StockIntakeLineRequest(prodA, 10, 300_000L, null, LocalDate.of(2026, 10, 1)))
        ), "127.0.0.1");
        Long batch1Id = batch1.batchId();
        Long lot1DetailId = jdbc.queryForObject(
                "SELECT detail_id FROM import_details WHERE batch_id = ? AND product_id = ?",
                Long.class, batch1Id, prodA
        );

        // Intake Lot 2 (newer mfgDate -> later expiryDate) = 15 bags for prodA + 20 bags for prodB
        var batch2 = intakeService.intake(adminId, new StockIntakeRequest(
                sup.getSupplierId(), LocalDate.of(2026, 12, 5), "Lot 2 newer",
                List.of(
                        new StockIntakeLineRequest(prodA, 15, 305_000L, null, LocalDate.of(2026, 11, 15)),
                        new StockIntakeLineRequest(prodB, 20, 280_000L, null, LocalDate.of(2026, 11, 15))
                )
        ), "127.0.0.1");
        Long batch2Id = batch2.batchId();
        Long lot2DetailId = jdbc.queryForObject(
                "SELECT detail_id FROM import_details WHERE batch_id = ? AND product_id = ?",
                Long.class, batch2Id, prodA
        );

        Long existingOrderId = findAnyOrderId();
        Long existingFeedUsageId = findAnyFeedUsageId();

        // Issue batch in reverse product_id order [prodB, prodA] — prodA needs 12 bags (10 from lot1 + 2 from lot2)
        warehouseApi.issueForSaleBatch(
                existingOrderId,
                List.of(
                        new WarehouseApi.SaleIssueLine(prodB, 5),
                        new WarehouseApi.SaleIssueLine(prodA, 12)
                ),
                adminId
        );

        // Verify FIFO lot balances in v_lot_balances
        Integer lot1Rem = jdbc.queryForObject(
                "SELECT qty_remaining FROM v_lot_balances WHERE detail_id = ?",
                Integer.class, lot1DetailId
        );
        Integer lot2Rem = jdbc.queryForObject(
                "SELECT qty_remaining FROM v_lot_balances WHERE detail_id = ?",
                Integer.class, lot2DetailId
        );
        assertEquals(0, lot1Rem, "Older lot 1 must be fully consumed first (FIFO)");
        assertEquals(13, lot2Rem, "Newer lot 2 must have 15 - 2 = 13 remaining");

        // Verify INSUFFICIENT_STOCK rejects over-deduction (no GREATEST(0, ...) silent clamping!)
        BusinessException ex = assertThrows(BusinessException.class, () ->
                warehouseApi.issueForSale(existingOrderId, prodA, 100, adminId)
        );
        assertEquals(ErrorCode.INSUFFICIENT_STOCK, ex.getErrorCode());

        // Transfer 5 bags of prodA to farm
        transferService.transfer(adminId, new StockTransferRequest(prodA, farmId, 5), "127.0.0.1");

        // FEED_ISSUE 3 bags at farm (farm has 5 -> deducts from farm)
        warehouseApi.issueForFeedUsage(existingFeedUsageId, prodA, 3, farmId, adminId);

        // FEED_ISSUE 4 bags at farm (farm only has 2 -> falls back to main warehouse which has 8!)
        warehouseApi.issueForFeedUsage(existingFeedUsageId, prodA, 4, farmId, adminId);

        // Positive and negative ADJUSTMENT at main warehouse
        adjustmentService.adjust(adminId, new StockAdjustmentRequest(prodA, null, 2, "Kiểm kê thừa 2 bao"), "127.0.0.1");
        adjustmentService.adjust(adminId, new StockAdjustmentRequest(prodA, null, -1, "Kiểm kê rách 1 bao"), "127.0.0.1");

        // Verify ZERO drift between inventories.quantity and v_stock_balances.balance_qty for BOTH main & farm!
        assertInventoryMatchesMovements(prodA, null, 5);   // 25 - 12 (sale) - 5 (transfer) - 4 (feed fallback) + 2 - 1 = 5
        assertInventoryMatchesMovements(prodA, farmId, 2); // 0 + 5 (transfer) - 3 (feed) = 2
        assertInventoryMatchesMovements(prodB, null, 15);  // 20 - 5 (sale) = 15
    }

    private void assertInventoryMatchesMovements(Long productId, Long farmId, int expectedQty) {
        Integer invQty;
        Integer movQty;
        if (farmId == null) {
            invQty = jdbc.queryForObject(
                    "SELECT quantity FROM inventories WHERE product_id = ? AND farm_id IS NULL",
                    Integer.class, productId
            );
            movQty = jdbc.queryForObject(
                    "SELECT quantity FROM v_stock_balances WHERE product_id = ? AND farm_id IS NULL",
                    Integer.class, productId
            );
        } else {
            invQty = jdbc.queryForObject(
                    "SELECT quantity FROM inventories WHERE product_id = ? AND farm_id = ?",
                    Integer.class, productId, farmId
            );
            movQty = jdbc.queryForObject(
                    "SELECT quantity FROM v_stock_balances WHERE product_id = ? AND farm_id = ?",
                    Integer.class, productId, farmId
            );
        }
        assertEquals(expectedQty, invQty, "inventories.quantity mismatch for product " + productId + " farm " + farmId);
        assertEquals(invQty, movQty, "DRIFT detected between inventories and v_stock_balances for product " + productId + " farm " + farmId);
    }

    private Long findUserId(String roleCode) {
        return jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = ? AND u.is_active = TRUE LIMIT 1",
                Long.class, roleCode
        );
    }

    private Long findAnyFarmId() {
        return jdbc.queryForObject("SELECT farm_id FROM farms WHERE is_active = TRUE ORDER BY farm_id ASC LIMIT 1", Long.class);
    }

    private Long findAnyOrderId() {
        List<Long> ids = jdbc.queryForList("SELECT order_id FROM orders ORDER BY order_id ASC LIMIT 1", Long.class);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private Long findAnyFeedUsageId() {
        List<Long> ids = jdbc.queryForList("SELECT usage_id FROM feed_usages ORDER BY usage_id ASC LIMIT 1", Long.class);
        return ids.isEmpty() ? null : ids.get(0);
    }
}
