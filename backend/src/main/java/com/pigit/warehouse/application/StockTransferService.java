package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.domain.StockMovement;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.infrastructure.StockMovementJpaRepository;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockTransferRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockTransferResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class StockTransferService {

    private final InventoryRepository inventoryRepository;
    private final StockMovementJpaRepository stockMovementRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public StockTransferService(
            InventoryRepository inventoryRepository,
            StockMovementJpaRepository stockMovementRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.inventoryRepository = inventoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public StockTransferResponse transfer(Long actorUserId, StockTransferRequest req, String ip) {
        Long productId = req.productId();
        Long toFarmId = req.farmId();
        int qty = req.qty();

        inventoryRepository.lockInventoryRowsInProductOrder(List.of(productId), null);
        // Atomic deduction from home warehouse — throws INSUFFICIENT_STOCK if not enough
        inventoryRepository.deductAtomic(productId, null, qty);
        inventoryRepository.addInventory(productId, toFarmId, qty);

        Instant now = clock.now();
        List<InventoryRepository.LotAllocation> fifoLots = inventoryRepository.allocateFifo(productId, null, qty);
        for (InventoryRepository.LotAllocation lot : fifoLots) {
            stockMovementRepository.save(StockMovement.forTransferOut(
                    productId, null, lot.quantity(), lot.importDetailId(),
                    "Xuất chuyển sang trại heo #" + toFarmId, actorUserId, now
            ));
        }
        stockMovementRepository.save(StockMovement.forTransferIn(
                productId, toFarmId, qty, null,
                "Nhận cám từ kho cửa hàng", actorUserId, now
        ));

        identityApi.audit(actorUserId, "STOCK_TRANSFER", "inventories", productId,
                null, Map.of("productId", productId, "toFarmId", toFarmId, "qty", qty), ip);
        return new StockTransferResponse("Đã chuyển " + qty + " bao cám về kho trại thành công!");
    }
}
