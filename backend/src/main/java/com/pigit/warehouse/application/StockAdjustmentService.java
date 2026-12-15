package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.domain.StockMovement;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.infrastructure.ProductJpaRepository;
import com.pigit.warehouse.infrastructure.StockMovementJpaRepository;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockAdjustmentRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockAdjustmentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class StockAdjustmentService {

    private final ProductJpaRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final StockMovementJpaRepository stockMovementRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public StockAdjustmentService(
            ProductJpaRepository productRepository,
            InventoryRepository inventoryRepository,
            StockMovementJpaRepository stockMovementRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public StockAdjustmentResponse adjust(Long adminUserId, StockAdjustmentRequest req, String ip) {
        if (req.qtyDelta() == 0) {
            throw new IllegalArgumentException("Số lượng điều chỉnh kiểm kê phải khác 0.");
        }
        if (productRepository.findByProductIdAndActiveTrue(req.productId()).isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy sản phẩm #" + req.productId());
        }

        Long productId = req.productId();
        Long farmId = req.farmId();
        int delta = req.qtyDelta();
        String note = (req.note() != null && !req.note().isBlank()) ? req.note().trim() : "Điều chỉnh kiểm kê kho";
        Instant now = clock.now();

        inventoryRepository.lockInventoryRowsInProductOrder(List.of(productId), farmId);

        if (delta > 0) {
            inventoryRepository.addInventory(productId, farmId, delta);
            stockMovementRepository.save(StockMovement.forAdjustment(
                    productId, farmId, delta, null, note, adminUserId, now
            ));
        } else {
            int absQty = -delta;
            inventoryRepository.deductAtomic(productId, farmId, absQty);
            List<InventoryRepository.LotAllocation> fifoLots = inventoryRepository.allocateFifo(productId, farmId, absQty);
            for (InventoryRepository.LotAllocation lot : fifoLots) {
                stockMovementRepository.save(StockMovement.forAdjustment(
                        productId, farmId, -lot.quantity(), lot.importDetailId(), note, adminUserId, now
                ));
            }
        }

        identityApi.audit(
                adminUserId,
                "STOCK_ADJUSTMENT",
                "inventories",
                productId,
                null,
                Map.of("productId", productId, "farmId", farmId != null ? farmId : 0L, "qtyDelta", delta, "note", note),
                ip
        );
        return new StockAdjustmentResponse(productId, delta, "Đã ghi nhận điều chỉnh kiểm kê kho thành công.");
    }
}
